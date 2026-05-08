package com.secureshare.backend.dto;

import com.secureshare.backend.entity.Role;

public record RoleUpdateRequest(Role newRole) {
}