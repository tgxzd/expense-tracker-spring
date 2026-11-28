package com.expensetracker.budget;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findByUserIdOrderByMonthDescIdAsc(Long userId);
    List<Budget> findByUserIdAndMonth(Long userId, LocalDate month);
    Optional<Budget> findByIdAndUserId(Long id, Long userId);
}
