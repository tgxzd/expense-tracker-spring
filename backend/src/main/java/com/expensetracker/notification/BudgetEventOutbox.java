package com.expensetracker.notification;

import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class BudgetEventOutbox {
    private final JdbcTemplate jdbc;

    public BudgetEventOutbox(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void enqueue(Long userId, LocalDate month) {
        jdbc.update("INSERT INTO budget_recalculation_outbox (user_id, month) VALUES (?, ?)",
            userId, month.withDayOfMonth(1));
    }
}
