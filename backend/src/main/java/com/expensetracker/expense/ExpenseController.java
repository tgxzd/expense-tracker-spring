package com.expensetracker.expense;

import com.expensetracker.common.CurrentUser;
import com.expensetracker.common.PageView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/expenses")
@SecurityRequirement(name = "bearerAuth")
public class ExpenseController {
    private final ExpenseRepository expenses;
    private final ExpenseService service;
    ExpenseController(ExpenseRepository expenses, ExpenseService service) {
        this.expenses = expenses;
        this.service = service;
    }

    public record ExpenseRequest(@Schema(example = "1") @NotNull Long categoryId,
                                 @Schema(example = "42.50") @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
                                 @Schema(example = "Lunch") @Size(max = 500) String description,
                                 @Schema(example = "2026-11-28") @NotNull LocalDate expenseDate) {}
    public record ExpenseView(Long id, Long categoryId, String categoryName, BigDecimal amount,
                              String description, LocalDate expenseDate, Instant createdAt, Instant updatedAt) {
        public static ExpenseView of(Expense expense) {
            return new ExpenseView(expense.getId(), expense.getCategory().getId(), expense.getCategory().getName(),
                expense.getAmount(), expense.getDescription(), expense.getExpenseDate(),
                expense.getCreatedAt(), expense.getUpdatedAt());
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public PageView<ExpenseView> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "date_desc") String sort) {
        if (page < 0 || size < 1 || size > 100)
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        if (from != null && to != null && from.isAfter(to))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "From date must be on or before to date");
        Sort order = switch (sort) {
            case "date_desc" -> Sort.by(Sort.Order.desc("expenseDate"), Sort.Order.desc("id"));
            case "date_asc" -> Sort.by(Sort.Order.asc("expenseDate"), Sort.Order.asc("id"));
            case "amount_desc" -> Sort.by(Sort.Order.desc("amount"), Sort.Order.desc("id"));
            case "amount_asc" -> Sort.by(Sort.Order.asc("amount"), Sort.Order.asc("id"));
            default -> throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid sort");
        };
        return PageView.of(expenses.search(CurrentUser.id(jwt), categoryId, q == null ? "" : q.trim(),
            from, to, PageRequest.of(page, size, order)), ExpenseView::of);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ExpenseView get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ExpenseView.of(service.get(CurrentUser.id(jwt), id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ExpenseRequest request) {
        return ExpenseView.of(service.create(CurrentUser.id(jwt), request));
    }

    @PutMapping("/{id}")
    public ExpenseView update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                              @Valid @RequestBody ExpenseRequest request) {
        return ExpenseView.of(service.update(CurrentUser.id(jwt), id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(CurrentUser.id(jwt), id);
    }
}
