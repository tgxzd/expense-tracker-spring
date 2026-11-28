package com.expensetracker.report;

import com.expensetracker.common.CurrentUser;
import com.expensetracker.budget.Budget;
import com.expensetracker.budget.BudgetRepository;
import com.expensetracker.expense.ExpenseController.ExpenseView;
import com.expensetracker.expense.ExpenseRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/dashboard")
@SecurityRequirement(name = "bearerAuth")
public class DashboardController {
    private final ExpenseRepository expenses;
    private final BudgetRepository budgets;
    DashboardController(ExpenseRepository expenses, BudgetRepository budgets) {
        this.expenses = expenses;
        this.budgets = budgets;
    }

    public record CategoryTotal(Long categoryId, String categoryName, BigDecimal amount) {}
    public record MonthlyTotal(LocalDate month, BigDecimal amount) {}
    public record BudgetProgress(Long budgetId, String name, BigDecimal limit, BigDecimal spent,
                                 BigDecimal utilization) {}
    public record DashboardView(LocalDate month, BigDecimal total, List<CategoryTotal> categories,
                                List<ExpenseView> recentExpenses, List<MonthlyTotal> trend,
                                List<BudgetProgress> budgets) {}

    @GetMapping
    @Transactional(readOnly = true)
    public DashboardView get(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate month) {
        Long userId = CurrentUser.id(jwt);
        LocalDate selected = month == null ? LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")).withDayOfMonth(1) : month;
        if (selected.getDayOfMonth() != 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must be its first day");
        List<CategoryTotal> totals = expenses.totalsByCategory(userId, selected, selected.plusMonths(1)).stream()
            .map(row -> new CategoryTotal((Long) row[0], (String) row[1], (BigDecimal) row[2])).toList();
        List<ExpenseView> recent = expenses
            .findTop5ByUserIdAndExpenseDateGreaterThanEqualAndExpenseDateLessThanOrderByExpenseDateDescIdDesc(
                userId, selected, selected.plusMonths(1)).stream()
            .map(ExpenseView::of).toList();
        List<MonthlyTotal> trend = java.util.stream.IntStream.rangeClosed(0, 5)
            .mapToObj(offset -> selected.minusMonths(5L - offset))
            .map(start -> new MonthlyTotal(start, expenses.total(userId, start, start.plusMonths(1), null)))
            .toList();
        List<BudgetProgress> progress = budgets.findByUserIdAndMonth(userId, selected).stream()
            .map(budget -> budgetProgress(userId, budget)).toList();
        return new DashboardView(selected, expenses.total(userId, selected, selected.plusMonths(1), null),
            totals, recent, trend, progress);
    }

    private BudgetProgress budgetProgress(Long userId, Budget budget) {
        Long categoryId = budget.getCategory() == null ? null : budget.getCategory().getId();
        BigDecimal spent = expenses.total(userId, budget.getMonth(), budget.getMonth().plusMonths(1), categoryId);
        BigDecimal utilization = spent.multiply(BigDecimal.valueOf(100))
            .divide(budget.getAmount(), 1, RoundingMode.HALF_UP);
        return new BudgetProgress(budget.getId(),
            budget.getCategory() == null ? "Overall" : budget.getCategory().getName(),
            budget.getAmount(), spent, utilization);
    }
}
