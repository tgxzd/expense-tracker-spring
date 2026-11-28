package com.expensetracker.expense;

import com.expensetracker.category.CategoryRepository;
import com.expensetracker.user.User;
import com.expensetracker.user.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {
    @Mock ExpenseRepository expenses;
    @Mock CategoryRepository categories;
    @Mock UserRepository users;
    @Mock ApplicationEventPublisher events;
    @InjectMocks ExpenseService service;

    @Test
    void rejectsCategoryBelongingToAnotherUserBeforeSaving() {
        when(users.findById(1L)).thenReturn(Optional.of(new User("Alice", "alice@example.test", "hash")));
        when(categories.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());
        var request = new ExpenseController.ExpenseRequest(99L, new BigDecimal("25.00"),
            "Lunch", LocalDate.of(2026, 11, 28));

        assertThrows(ResponseStatusException.class, () -> service.create(1L, request));
        verify(expenses, never()).save(any());
        verifyNoInteractions(events);
    }
}
