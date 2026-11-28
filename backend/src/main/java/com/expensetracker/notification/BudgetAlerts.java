package com.expensetracker.notification;

import com.expensetracker.budget.Budget;
import com.expensetracker.budget.BudgetRepository;
import com.expensetracker.expense.ExpenseRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@EnableKafka
public class BudgetAlerts {
    private final BudgetRepository budgets;
    private final ExpenseRepository expenses;
    private final NotificationRepository notifications;

    BudgetAlerts(BudgetRepository budgets, ExpenseRepository expenses, NotificationRepository notifications) {
        this.budgets = budgets;
        this.expenses = expenses;
        this.notifications = notifications;
    }

    @KafkaListener(topics = "${app.kafka.topic:expense-changed}", autoStartup = "${app.kafka.enabled:false}")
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
