package com.smartrecruitment.auth.dto;

import com.smartrecruitment.auth.entity.Role;

public record RegisterRequest(
        String email,
        String password,
        Role role
) {
}