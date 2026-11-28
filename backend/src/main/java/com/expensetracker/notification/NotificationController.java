package com.expensetracker.notification;

import com.expensetracker.common.CurrentUser;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationRepository notifications;
    NotificationController(NotificationRepository notifications) { this.notifications = notifications; }

    public record NotificationView(Long id, Long budgetId, short threshold, String message,
                                   boolean read, Instant createdAt) {
        static NotificationView of(Notification n) {
            return new NotificationView(n.getId(), n.getBudget().getId(), n.getThreshold(),
                n.getMessage(), n.isRead(), n.getCreatedAt());
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<NotificationView> list(@AuthenticationPrincipal Jwt jwt) {
        return notifications.findByUserIdOrderByCreatedAtDesc(CurrentUser.id(jwt)).stream()
            .map(NotificationView::of).toList();
    }

    @PatchMapping("/{id}/read")
    @Transactional
    public NotificationView markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Notification notification = notifications.findByIdAndUserId(id, CurrentUser.id(jwt))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.markRead();
        return NotificationView.of(notification);
    }
}
