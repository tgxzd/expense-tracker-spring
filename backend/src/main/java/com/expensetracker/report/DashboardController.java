package com.expensetracker.report;

import com.expensetracker.common.CurrentUser;
import com.expensetracker.expense.ExpenseController.ExpenseView;
import com.expensetracker.expense.ExpenseRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final ExpenseRepository expenses;
    DashboardController(ExpenseRepository expenses) { this.expenses = expenses; }

    public record CategoryTotal(Long categoryId, String categoryName, BigDecimal amount) {}
    public record DashboardView(LocalDate month, BigDecimal total, List<CategoryTotal> categories,
                                List<ExpenseView> recentExpenses) {}

    @GetMapping
    @Transactional(readOnly = true)
    public DashboardView get(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate month) {
        Long userId = CurrentUser.id(jwt);
        LocalDate selected = month == null ? LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur")).withDayOfMonth(1) : month;
        if (selected.getDayOfMonth() != 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must be its first day");
        List<CategoryTotal> totals = expenses.totalsByCategory(userId, selected, selected.plusMonths(1)).stream()
            .map(row -> new CategoryTotal((Long) row[0], (String) row[1], (BigDecimal) row[2])).toList();
        List<ExpenseView> recent = expenses.findTop5ByUserIdOrderByExpenseDateDescIdDesc(userId).stream()
            .map(ExpenseView::of).toList();
        return new DashboardView(selected, expenses.total(userId, selected, selected.plusMonths(1), null), totals, recent);
    }
}
