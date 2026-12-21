package com.smartrecruitment.auth.dto;

import com.smartrecruitment.auth.entity.Role;

public record LoginResponse(
        String token,
        Long userId,
        Role role,
        long expiresIn
) {
}