package com.expensetracker.common;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

public final class CurrentUser {
    private CurrentUser() {}
    public static Long id(Jwt jwt) {
        if (jwt == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in required");
        try { return Long.valueOf(jwt.getSubject()); }
        catch (NumberFormatException ex) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token"); }
    }
}
