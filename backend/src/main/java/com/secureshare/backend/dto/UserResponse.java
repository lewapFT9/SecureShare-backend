package com.secureshare.backend.dto;

import com.secureshare.backend.entity.Role;

public record UserResponse(String id, String username, Role role) {
}