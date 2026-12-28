package com.hcl.assignment7.dto;

import com.hcl.assignment7.entity.Role;

public record UserResponse(Long id, String username, Role role) {
}

