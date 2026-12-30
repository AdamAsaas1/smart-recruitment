package com.smartrecruitment.auth.dto;

import com.smartrecruitment.auth.entity.Role;

public record UserResponse(
        Long id,
        String email,
        Role role
        ) {
}