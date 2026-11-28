package com.expensetracker.expense;

import com.expensetracker.category.Category;
import com.expensetracker.category.CategoryRepository;
import com.expensetracker.user.User;
import com.expensetracker.user.UserRepository;
import java.time.LocalDate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExpenseService {
    private final ExpenseRepository expenses;
    private final CategoryRepository categories;
    private final UserRepository users;
    private final ApplicationEventPublisher events;

    ExpenseService(ExpenseRepository expenses, CategoryRepository categories, UserRepository users,
                   ApplicationEventPublisher events) {
        this.expenses = expenses;
        this.categories = categories;
        this.users = users;
        this.events = events;
    }

    @Transactional
    public Expense create(Long userId, ExpenseController.ExpenseRequest request) {
        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Expense expense = expenses.save(new Expense(user, ownedCategory(userId, request.categoryId()),
            request.amount(), request.description() == null ? "" : request.description().trim(), request.expenseDate()));
        changed(userId, expense.getExpenseDate());
        return expense;
    }

    @Transactional
    public Expense update(Long userId, Long expenseId, ExpenseController.ExpenseRequest request) {
        Expense expense = ownedExpense(userId, expenseId);
        LocalDate previousDate = expense.getExpenseDate();
        expense.update(ownedCategory(userId, request.categoryId()), request.amount(),
            request.description() == null ? "" : request.description().trim(), request.expenseDate());
        changed(userId, previousDate);
        if (!previousDate.withDayOfMonth(1).equals(request.expenseDate().withDayOfMonth(1))) changed(userId, request.expenseDate());
        return expense;
    }

    @Transactional
    public void delete(Long userId, Long expenseId) {
        Expense expense = ownedExpense(userId, expenseId);
        LocalDate date = expense.getExpenseDate();
        expenses.delete(expense);
        changed(userId, date);
    }

    @Transactional(readOnly = true)
    public Expense get(Long userId, Long expenseId) { return ownedExpense(userId, expenseId); }

    private Expense ownedExpense(Long userId, Long id) {
        return expenses.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Expense not found"));
    }
    private Category ownedCategory(Long userId, Long id) {
        return categories.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid category"));
    }
    private void changed(Long userId, LocalDate date) {
        events.publishEvent(new ExpenseChanged(userId, date.withDayOfMonth(1)));
    }
}
