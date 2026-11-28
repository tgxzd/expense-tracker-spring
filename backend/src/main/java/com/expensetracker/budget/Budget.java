package com.expensetracker.budget;

import com.expensetracker.category.Category;
import com.expensetracker.user.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "budgets")
public class Budget {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;
    @Column(nullable = false)
    private LocalDate month;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Budget() {}
    public Budget(User user, Category category, LocalDate month, BigDecimal amount) {
        this.user = user;
        this.category = category;
        this.month = month;
        this.amount = amount;
    }
    public void update(Category category, LocalDate month, BigDecimal amount) {
        this.category = category;
        this.month = month;
        this.amount = amount;
    }
    public Long getId() { return id; }
    public User getUser() { return user; }
    public Category getCategory() { return category; }
    public LocalDate getMonth() { return month; }
    public BigDecimal getAmount() { return amount; }
    public Instant getCreatedAt() { return createdAt; }
}
