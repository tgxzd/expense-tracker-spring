package com.expensetracker.notification;

import com.expensetracker.common.CurrentUser;
import com.expensetracker.common.PageView;
import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/notifications")
@SecurityRequirement(name = "bearerAuth")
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
    public PageView<NotificationView> list(@AuthenticationPrincipal Jwt jwt,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        return PageView.of(notifications.findByUserId(CurrentUser.id(jwt),
            PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")))),
            NotificationView::of);
    }

    public record UnreadCount(long count) {}

    @GetMapping("/unread-count")
    @Transactional(readOnly = true)
    public UnreadCount unreadCount(@AuthenticationPrincipal Jwt jwt) {
        return new UnreadCount(notifications.countByUserIdAndReadFalse(CurrentUser.id(jwt)));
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
