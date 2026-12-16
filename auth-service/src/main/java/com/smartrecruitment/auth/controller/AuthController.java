package com.smartrecruitment.auth.controller;

import com.smartrecruitment.auth.dto.RegisterRequest;
import com.smartrecruitment.auth.dto.UserResponse;
import com.smartrecruitment.auth.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@RequestBody RegisterRequest request) {
        return authService.register(request);
    }
}