package com.expensetracker.expense;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    Optional<Expense> findByIdAndUserId(Long id, Long userId);

    @Query(value = "select e from Expense e where e.user.id = :userId " +
           "and (:categoryId is null or e.category.id = :categoryId) " +
           "and lower(e.description) like concat('%', lower(:query), '%') " +
           "and (:from is null or e.expenseDate >= :from) " +
           "and (:to is null or e.expenseDate <= :to)",
           countQuery = "select count(e) from Expense e where e.user.id = :userId " +
           "and (:categoryId is null or e.category.id = :categoryId) " +
           "and lower(e.description) like concat('%', lower(:query), '%') " +
           "and (:from is null or e.expenseDate >= :from) " +
           "and (:to is null or e.expenseDate <= :to)")
    Page<Expense> search(@Param("userId") Long userId, @Param("categoryId") Long categoryId,
                         @Param("query") String query,
                         @Param("from") LocalDate from, @Param("to") LocalDate to, Pageable pageable);

    @Query("select coalesce(sum(e.amount), 0) from Expense e where e.user.id = :userId " +
           "and e.expenseDate >= :from and e.expenseDate < :until " +
           "and (:categoryId is null or e.category.id = :categoryId)")
    BigDecimal total(@Param("userId") Long userId, @Param("from") LocalDate from,
                     @Param("until") LocalDate until, @Param("categoryId") Long categoryId);

    @Query("select e.category.id, e.category.name, sum(e.amount) from Expense e " +
           "where e.user.id = :userId and e.expenseDate >= :from and e.expenseDate < :until " +
           "group by e.category.id, e.category.name order by sum(e.amount) desc")
    List<Object[]> totalsByCategory(@Param("userId") Long userId, @Param("from") LocalDate from,
                                    @Param("until") LocalDate until);

    List<Expense> findTop5ByUserIdAndExpenseDateGreaterThanEqualAndExpenseDateLessThanOrderByExpenseDateDescIdDesc(
        Long userId, LocalDate from, LocalDate until);
}
