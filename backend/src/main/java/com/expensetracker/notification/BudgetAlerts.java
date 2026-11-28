package com.expensetracker.notification;

import com.expensetracker.budget.Budget;
import com.expensetracker.budget.BudgetRepository;
import com.expensetracker.expense.ExpenseChanged;
import com.expensetracker.expense.ExpenseRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@EnableKafka
public class BudgetAlerts {
    private static final Logger log = LoggerFactory.getLogger(BudgetAlerts.class);
    private final BudgetRepository budgets;
    private final ExpenseRepository expenses;
    private final NotificationRepository notifications;
    private final KafkaTemplate<String, String> kafka;
    private final boolean enabled;

    BudgetAlerts(BudgetRepository budgets, ExpenseRepository expenses, NotificationRepository notifications,
                 KafkaTemplate<String, String> kafka, @Value("${app.kafka.enabled:false}") boolean enabled) {
        this.budgets = budgets;
        this.expenses = expenses;
        this.notifications = notifications;
        this.kafka = kafka;
        this.enabled = enabled;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Async
    public void publish(ExpenseChanged event) {
        if (enabled) kafka.send("expense-changed", event.userId().toString(), event.userId() + ":" + event.month())
            .whenComplete((result, error) -> {
                if (error != null) log.error("Could not publish budget recalculation event", error);
            });
    }

    @KafkaListener(topics = "expense-changed", autoStartup = "${app.kafka.enabled:false}")
    @Transactional
    public void consume(String message) {
        String[] parts = message.split(":", 2);
        Long userId = Long.valueOf(parts[0]);
        LocalDate month = LocalDate.parse(parts[1]);
        for (Budget budget : budgets.findByUserIdAndMonth(userId, month)) {
            Long categoryId = budget.getCategory() == null ? null : budget.getCategory().getId();
            BigDecimal spent = expenses.total(userId, month, month.plusMonths(1), categoryId);
            if (spent.multiply(BigDecimal.valueOf(100)).compareTo(budget.getAmount().multiply(BigDecimal.valueOf(80))) >= 0)
                alert(budget, (short) 80);
            if (spent.compareTo(budget.getAmount()) >= 0) alert(budget, (short) 100);
        }
    }

    private void alert(Budget budget, short threshold) {
        if (notifications.existsByBudgetIdAndThreshold(budget.getId(), threshold)) return;
        String scope = budget.getCategory() == null ? "overall" : budget.getCategory().getName();
        notifications.save(new Notification(budget.getUser(), budget, threshold,
            scope + " budget reached " + threshold + "% for " + budget.getMonth()));
    }
}
