package com.expensetracker.notification;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Notification> findByIdAndUserId(Long id, Long userId);
    boolean existsByBudgetIdAndThreshold(Long budgetId, short threshold);
    void deleteByBudgetId(Long budgetId);
}
