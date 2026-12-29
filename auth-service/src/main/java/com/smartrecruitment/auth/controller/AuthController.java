package com.smartrecruitment.auth.controller;

import com.smartrecruitment.auth.dto.RegisterRequest;
import com.smartrecruitment.auth.dto.UserResponse;
import com.smartrecruitment.auth.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.smartrecruitment.auth.dto.LoginRequest;
import com.smartrecruitment.auth.dto.LoginResponse;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public record PasswordChange(String currentPassword,
                                 String newPassword) {}

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestHeader("X-User-Id") Long userId,
                               @RequestBody PasswordChange request) {
        if (request.currentPassword() == null || request.newPassword() == null || request.newPassword().isBlank()
                || request.newPassword().length() < 8) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        authService.changePassword(userId, request.currentPassword(), request.newPassword());
    }

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@RequestBody RegisterRequest request) {
        return authService.register(request);
    }
    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }
    @GetMapping("/me")
    public UserResponse me(@RequestHeader("X-User-Id") Long userId) {
        return authService.me(userId);
    }

}
