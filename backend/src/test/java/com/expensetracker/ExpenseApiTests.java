package com.expensetracker;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ExpenseApiTests {
    @Autowired MockMvc mvc;

    @Test
    void expensesArePrivateAndAmountsMustBePositive() throws Exception {
        mvc.perform(get("/api/v1/expenses")).andExpect(status().isUnauthorized());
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
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/expenses").param("q", "lUnCh").header("Authorization", bearer(alice)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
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
