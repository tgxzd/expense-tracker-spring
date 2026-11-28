package com.expensetracker.notification;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final boolean enabled;
    private final String topic;

    public OutboxPublisher(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka,
                           @Value("${app.kafka.enabled:false}") boolean enabled,
                           @Value("${app.kafka.topic:expense-changed}") String topic) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.enabled = enabled;
        this.topic = topic;
    }

    private record PendingEvent(Long id, Long userId, LocalDate month) {}

    @Transactional
    public void publishPending() {
        if (!enabled) return;
        List<PendingEvent> pending = jdbc.query("""
            SELECT id, user_id, month
            FROM budget_recalculation_outbox
            WHERE published_at IS NULL
            ORDER BY id
            LIMIT 25
            FOR UPDATE SKIP LOCKED
            """, (rs, row) -> new PendingEvent(
                rs.getLong("id"), rs.getLong("user_id"), rs.getDate("month").toLocalDate()));
        for (PendingEvent event : pending) {
            try {
                kafka.send(topic, event.userId().toString(),
                    event.userId() + ":" + event.month()).get(10, TimeUnit.SECONDS);
                jdbc.update("UPDATE budget_recalculation_outbox SET published_at = NOW() WHERE id = ?", event.id());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Budget event publication interrupted", ex);
            } catch (Exception ex) {
                log.warn("Budget event publication failed; the outbox row will be retried", ex);
                throw new IllegalStateException("Budget event publication failed", ex);
            }
        }
    }

    @Transactional
    public void removeOldPublishedRows() {
        jdbc.update("DELETE FROM budget_recalculation_outbox WHERE published_at < NOW() - INTERVAL '30 days'");
    }
}
