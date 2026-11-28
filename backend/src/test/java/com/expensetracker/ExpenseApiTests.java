package com.expensetracker;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ExpenseApiTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void expensesArePrivateAndAmountsMustBePositive() throws Exception {
        mvc.perform(get("/api/v1/expenses")).andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));
        String alice = register("Alice");
        String bob = register("Bob");
        Number categoryId = JsonPath.read(mvc.perform(get("/api/v1/categories").header("Authorization", bearer(alice)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$[0].id");

        String valid = """
            {"categoryId":%d,"amount":50.00,"description":"Lunch","expenseDate":"2026-11-28"}
            """.formatted(categoryId.longValue());
        String created = mvc.perform(post("/api/v1/expenses").header("Authorization", bearer(alice))
            .contentType(MediaType.APPLICATION_JSON).content(valid))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number expenseId = JsonPath.read(created, "$.id");

        mvc.perform(get("/api/v1/expenses/{id}", expenseId.longValue()).header("Authorization", bearer(bob)))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/expenses").header("Authorization", bearer(bob)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(get("/api/v1/expenses").param("q", "lUnCh").header("Authorization", bearer(alice)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1));
        mvc.perform(post("/api/v1/expenses").header("Authorization", bearer(alice))
            .contentType(MediaType.APPLICATION_JSON).content(valid.replace("50.00", "-1.00")))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.amount").exists());
    }

    @Test
    void budgetUsesOnlyEligibleExpenses() throws Exception {
        String token = register("Budget User");
        String auth = bearer(token);
        Number categoryId = JsonPath.read(mvc.perform(get("/api/v1/categories").header("Authorization", auth))
            .andReturn().getResponse().getContentAsString(), "$[0].id");
        mvc.perform(post("/api/v1/expenses").header("Authorization", auth)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"categoryId":%d,"amount":80.00,"description":"Food","expenseDate":"2026-11-28"}
                """.formatted(categoryId.longValue()))).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/budgets").header("Authorization", auth)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"categoryId":%d,"month":"2026-11-01","amount":100.00}
                """.formatted(categoryId.longValue())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.spent").value(80.0))
            .andExpect(jsonPath("$.remaining").value(20.0))
            .andExpect(jsonPath("$.utilization").value(80.0));
    }

    @Test
    void paginationDashboardAndOutboxUseTheSelectedMonth() throws Exception {
        String auth = bearer(register("Page User"));
        Number categoryId = JsonPath.read(mvc.perform(get("/api/v1/categories").header("Authorization", auth))
            .andReturn().getResponse().getContentAsString(), "$[0].id");
        for (String expense : new String[] {
            """
            {"categoryId":%d,"amount":40.00,"description":"November","expenseDate":"2026-11-28"}
            """.formatted(categoryId.longValue()),
            """
            {"categoryId":%d,"amount":10.00,"description":"October","expenseDate":"2026-10-28"}
            """.formatted(categoryId.longValue())
        }) {
            mvc.perform(post("/api/v1/expenses").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(expense))
                .andExpect(status().isCreated());
        }
        mvc.perform(get("/api/v1/expenses").header("Authorization", auth)
            .param("size", "1").param("sort", "amount_asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalItems").value(2))
            .andExpect(jsonPath("$.items[0].description").value("October"));
        mvc.perform(get("/api/v1/expenses").header("Authorization", auth).param("size", "101"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/dashboard").header("Authorization", auth).param("month", "2026-11-01"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(40.0))
            .andExpect(jsonPath("$.recentExpenses.length()").value(1))
            .andExpect(jsonPath("$.recentExpenses[0].description").value("November"))
            .andExpect(jsonPath("$.trend.length()").value(6));
        mvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.count").value(0));
        Integer pending = jdbc.queryForObject(
            "SELECT COUNT(*) FROM budget_recalculation_outbox WHERE published_at IS NULL", Integer.class);
        org.junit.jupiter.api.Assertions.assertTrue(pending != null && pending >= 2);
    }

    @Test
    void databaseRejectsAnotherUsersCategory() throws Exception {
        String alice = bearer(register("Owner"));
        String bob = bearer(register("Other Owner"));
        Number aliceId = JsonPath.read(mvc.perform(get("/api/v1/users/me").header("Authorization", alice))
            .andReturn().getResponse().getContentAsString(), "$.id");
        Number bobCategoryId = JsonPath.read(mvc.perform(get("/api/v1/categories").header("Authorization", bob))
            .andReturn().getResponse().getContentAsString(), "$[0].id");
        org.junit.jupiter.api.Assertions.assertThrows(
            org.springframework.dao.DataIntegrityViolationException.class,
            () -> jdbc.update("""
                INSERT INTO expenses (user_id, category_id, amount, expense_date)
                VALUES (?, ?, 1.00, DATE '2026-11-28')
                """, aliceId.longValue(), bobCategoryId.longValue()));
    }

    private String register(String name) throws Exception {
        String response = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"name":"%s","email":"%s@example.test","password":"example-password-123"}
                """.formatted(name, UUID.randomUUID())))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private String bearer(String token) { return "Bearer " + token; }
}
