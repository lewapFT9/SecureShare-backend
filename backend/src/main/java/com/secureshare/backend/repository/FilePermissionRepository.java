package com.secureshare.backend.repository;

import com.secureshare.backend.entity.FilePermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FilePermissionRepository extends JpaRepository<FilePermission, String> {
    boolean existsByFileIdAndUserIdAndGranted(String fileId, String userId, boolean granted);
    Optional<FilePermission> findByFileIdAndUserId(String fileId, String userId);
    void deleteByFileId(String fileId);
}
