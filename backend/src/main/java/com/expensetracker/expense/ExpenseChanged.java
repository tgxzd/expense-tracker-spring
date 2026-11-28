package com.expensetracker.expense;

import java.time.LocalDate;

public record ExpenseChanged(Long userId, LocalDate month) {}
