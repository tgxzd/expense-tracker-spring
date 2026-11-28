package com.expensetracker.category;

import com.expensetracker.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "categories")
public class Category {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Category() {}
    public Category(User user, String name) { this.user = user; this.name = name; }
    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getName() { return name; }
    public Instant getCreatedAt() { return createdAt; }
}
