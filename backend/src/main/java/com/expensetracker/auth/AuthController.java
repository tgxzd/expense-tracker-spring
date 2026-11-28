package com.expensetracker.auth;

import com.expensetracker.category.Category;
import com.expensetracker.category.CategoryRepository;
import com.expensetracker.common.CurrentUser;
import com.expensetracker.user.User;
import com.expensetracker.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final UserRepository users;
    private final CategoryRepository categories;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;

    AuthController(UserRepository users, CategoryRepository categories, PasswordEncoder passwords, JwtEncoder tokens) {
        this.users = users;
        this.categories = categories;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    public record RegisterRequest(@Schema(example = "Aizad") @NotBlank @Size(max = 120) String name,
                                  @Schema(example = "aizad@example.test") @NotBlank @Email @Size(max = 320) String email,
                                  @Schema(example = "example-password-123") @NotBlank @Size(min = 8, max = 72) String password) {}
    public record LoginRequest(@Schema(example = "aizad@example.test") @NotBlank String email,
                               @Schema(example = "example-password-123") @NotBlank String password) {}
    public record UserView(Long id, String name, String email) {
        static UserView of(User user) { return new UserView(user.getId(), user.getName(), user.getEmail()); }
    }
    public record AuthResponse(String token, UserView user) {}

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        User user = users.saveAndFlush(new User(request.name().trim(), email, passwords.encode(request.password())));
        for (String name : List.of("Food", "Transport", "Shopping", "Bills", "Other")) {
            categories.save(new Category(user, name));
        }
        return new AuthResponse(token(user), UserView.of(user));
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!passwords.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        return new AuthResponse(token(user), UserView.of(user));
    }

    @GetMapping("/users/me")
    @SecurityRequirement(name = "bearerAuth")
    public UserView me(@AuthenticationPrincipal Jwt jwt) {
        User user = users.findById(CurrentUser.id(jwt))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        return UserView.of(user);
    }

    private String token(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("expense-tracker")
            .subject(user.getId().toString()).issuedAt(now).expiresAt(now.plus(12, ChronoUnit.HOURS)).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return tokens.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
