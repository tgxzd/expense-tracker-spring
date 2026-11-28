package com.expensetracker.budget;

import com.expensetracker.category.Category;
import com.expensetracker.category.CategoryRepository;
import com.expensetracker.common.CurrentUser;
import com.expensetracker.notification.BudgetEventOutbox;
import com.expensetracker.expense.ExpenseRepository;
import com.expensetracker.notification.NotificationRepository;
import com.expensetracker.user.User;
import com.expensetracker.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/budgets")
@SecurityRequirement(name = "bearerAuth")
public class BudgetController {
    private final BudgetRepository budgets;
    private final ExpenseRepository expenses;
    private final CategoryRepository categories;
    private final UserRepository users;
    private final NotificationRepository notifications;
    private final BudgetEventOutbox outbox;

    BudgetController(BudgetRepository budgets, ExpenseRepository expenses, CategoryRepository categories,
                     UserRepository users, NotificationRepository notifications, BudgetEventOutbox outbox) {
        this.budgets = budgets;
        this.expenses = expenses;
        this.categories = categories;
        this.users = users;
        this.notifications = notifications;
        this.outbox = outbox;
    }

    public record BudgetRequest(@Schema(example = "1", nullable = true) Long categoryId,
                                @Schema(example = "2026-11-01") @NotNull LocalDate month,
                                @Schema(example = "500.00") @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount) {}
    public record BudgetView(Long id, Long categoryId, String categoryName, LocalDate month,
                             BigDecimal amount, BigDecimal spent, BigDecimal remaining, BigDecimal utilization) {}

    @GetMapping
    @Transactional(readOnly = true)
    public List<BudgetView> list(@AuthenticationPrincipal Jwt jwt) {
        Long userId = CurrentUser.id(jwt);
        return budgets.findByUserIdOrderByMonthDescIdAsc(userId).stream().map(b -> view(userId, b)).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public BudgetView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BudgetRequest request) {
        Long userId = CurrentUser.id(jwt);
        validateMonth(request.month());
        ensureUnique(userId, request.month(), request.categoryId(), null);
        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Budget budget = budgets.save(new Budget(user, ownedCategory(userId, request.categoryId()),
            request.month(), request.amount()));
        outbox.enqueue(userId, request.month());
        return view(userId, budget);
    }

    @PutMapping("/{id}")
    @Transactional
    public BudgetView update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                             @Valid @RequestBody BudgetRequest request) {
        Long userId = CurrentUser.id(jwt);
        validateMonth(request.month());
        Budget budget = budgets.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Budget not found"));
        ensureUnique(userId, request.month(), request.categoryId(), id);
        LocalDate oldMonth = budget.getMonth();
        Long oldCategoryId = budget.getCategory() == null ? null : budget.getCategory().getId();
        if (!oldMonth.equals(request.month()) || !Objects.equals(oldCategoryId, request.categoryId())
                || budget.getAmount().compareTo(request.amount()) != 0) {
            notifications.deleteByBudgetId(id);
        }
        budget.update(ownedCategory(userId, request.categoryId()), request.month(), request.amount());
        outbox.enqueue(userId, request.month());
        if (!oldMonth.equals(request.month())) outbox.enqueue(userId, oldMonth);
        return view(userId, budget);
    }

    private void ensureUnique(Long userId, LocalDate month, Long categoryId, Long excludingId) {
        boolean exists = budgets.findByUserIdAndMonth(userId, month).stream()
            .anyMatch(b -> !Objects.equals(b.getId(), excludingId) &&
                Objects.equals(b.getCategory() == null ? null : b.getCategory().getId(), categoryId));
        if (exists) throw new ResponseStatusException(HttpStatus.CONFLICT, "Budget already exists for this scope and month");
    }

    private Category ownedCategory(Long userId, Long categoryId) {
        if (categoryId == null) return null;
        return categories.findByIdAndUserId(categoryId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid category"));
    }

    private void validateMonth(LocalDate month) {
        if (month.getDayOfMonth() != 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must be its first day");
    }

    private BudgetView view(Long userId, Budget budget) {
        Category category = budget.getCategory();
        BigDecimal spent = expenses.total(userId, budget.getMonth(), budget.getMonth().plusMonths(1),
            category == null ? null : category.getId());
        BigDecimal utilization = spent.multiply(BigDecimal.valueOf(100))
            .divide(budget.getAmount(), 1, RoundingMode.HALF_UP);
        return new BudgetView(budget.getId(), category == null ? null : category.getId(),
            category == null ? null : category.getName(), budget.getMonth(), budget.getAmount(),
            spent, budget.getAmount().subtract(spent), utilization);
    }
}
