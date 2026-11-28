package com.expensetracker.notification;

import com.expensetracker.budget.Budget;
import com.expensetracker.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "budget_id", nullable = false)
    private Budget budget;
    @Column(nullable = false)
    private short threshold;
    @Column(nullable = false, length = 500)
    private String message;
    @Column(name = "is_read", nullable = false)
    private boolean read;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Notification() {}
    public Notification(User user, Budget budget, short threshold, String message) {
        this.user = user;
        this.budget = budget;
        this.threshold = threshold;
        this.message = message;
    }
    public void markRead() { read = true; }
    public Long getId() { return id; }
    public User getUser() { return user; }
    public Budget getBudget() { return budget; }
    public short getThreshold() { return threshold; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }
    public Instant getCreatedAt() { return createdAt; }
}
