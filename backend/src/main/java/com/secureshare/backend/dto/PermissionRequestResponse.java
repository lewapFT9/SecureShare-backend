package com.secureshare.backend.dto;

public record PermissionRequestResponse(
        String permissionId,
        String fileId,
        String originalFilename,
        String requesterUsername
) {}