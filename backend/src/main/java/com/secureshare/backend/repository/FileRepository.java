package com.secureshare.backend.repository;

import com.secureshare.backend.entity.AccessLevel;
import com.secureshare.backend.entity.FileMetadata;
import com.secureshare.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FileRepository extends JpaRepository<FileMetadata, String> {
   List<FileMetadata> findAllByOwnerUsername(String username);
   List<FileMetadata> findAllByOwnerUsernameAndIsPublicTrue(String username);
   List<FileMetadata> findAllByIsPublicTrueAndAccessLevel(AccessLevel accessLevel); }