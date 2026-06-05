package com.secureshare.backend.dto;

public record CurrentUserResponse(
        String username,
        String role
) {}