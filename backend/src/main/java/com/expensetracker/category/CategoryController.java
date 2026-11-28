package com.expensetracker.category;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.media.Schema;

import com.expensetracker.common.CurrentUser;
import com.expensetracker.user.User;
import com.expensetracker.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/categories")
@SecurityRequirement(name = "bearerAuth")
public class CategoryController {
    private final CategoryRepository categories;
    private final UserRepository users;
    CategoryController(CategoryRepository categories, UserRepository users) {
        this.categories = categories;
        this.users = users;
    }

    public record CategoryRequest(@Schema(example = "Groceries") @NotBlank @Size(max = 80) String name) {}
    public record CategoryView(Long id, String name) {
        public static CategoryView of(Category category) {
            return new CategoryView(category.getId(), category.getName());
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<CategoryView> list(@AuthenticationPrincipal Jwt jwt) {
        return categories.findByUserIdOrderByNameAsc(CurrentUser.id(jwt)).stream().map(CategoryView::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CategoryView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CategoryRequest request) {
        Long userId = CurrentUser.id(jwt);
        String name = request.name().trim();
        if (categories.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists");
        }
        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return CategoryView.of(categories.save(new Category(user, name)));
    }
}
