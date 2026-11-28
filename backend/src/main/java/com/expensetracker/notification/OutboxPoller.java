package com.expensetracker.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxPoller {
    private static final Logger log = LoggerFactory.getLogger(OutboxPoller.class);
    private final OutboxPublisher publisher;

    public OutboxPoller(OutboxPublisher publisher) {
        this.publisher = publisher;
    }

    @Scheduled(fixedDelayString = "${app.kafka.outbox-poll-ms:5000}",
               initialDelayString = "${app.kafka.outbox-poll-ms:5000}")
    public void poll() {
        try {
            publisher.publishPending();
        } catch (Exception error) {
            log.warn("Outbox polling failed and will be retried: {}", error.toString());
        }
    }

    @Scheduled(cron = "0 0 3 * * *")
    public void clean() {
        try {
            publisher.removeOldPublishedRows();
        } catch (Exception error) {
            log.warn("Outbox cleanup failed and will be retried: {}", error.toString());
        }
    }
}
