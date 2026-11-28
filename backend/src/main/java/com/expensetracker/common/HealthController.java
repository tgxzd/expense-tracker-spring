package com.expensetracker.common;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Health(String status) {}

    @GetMapping("/health")
    public Health get() {
        jdbc.queryForObject("SELECT 1", Integer.class);
        return new Health("UP");
    }
}
