package com.secureshare.backend.controller;

import com.secureshare.backend.entity.AccessLevel;
import com.secureshare.backend.entity.FileMetadata;
import com.secureshare.backend.service.FileService;
import com.secureshare.backend.service.FileValidator;
import com.secureshare.backend.service.MinioService;
import com.secureshare.backend.service.VirusTotalService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final MinioService minioService;
    private final FileValidator fileValidator;
    private final VirusTotalService virusTotalService;
    private final FileService fileService;

    public FileController(MinioService minioService, FileValidator fileValidator, VirusTotalService virusTotalService, FileService fileService) {
        this.minioService = minioService;
        this.fileValidator = fileValidator;
        this.virusTotalService = virusTotalService;
        this.fileService = fileService;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "PUBLIC") AccessLevel accessLevel,
            @AuthenticationPrincipal String username) {
        try {
            fileValidator.validateFile(file);
            virusTotalService.scanFile(file);
            String storedName = minioService.uploadFile(file, username, accessLevel);
            return ResponseEntity.ok("Plik zapisany jako " + accessLevel + " przez " + username);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/download/{id}")
    public ResponseEntity<byte[]> downloadFile(
            @PathVariable String id,
            java.security.Principal principal) {

        String username = (principal != null) ? principal.getName() : null;

        try {
            byte[] fileData = fileService.getDecryptedFile(id, username);
            FileMetadata metadata = fileService.getMetadata(id);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + metadata.getOriginalFilename() + "\"")
                    .contentType(MediaType.parseMediaType(metadata.getContentType()))
                    .body(fileData);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }


    @PostMapping("/{fileId}/request-access")
    public ResponseEntity<String> requestAccess(@PathVariable String fileId, @AuthenticationPrincipal String username) {
        try {
            fileService.requestAccess(fileId, username);
            return ResponseEntity.ok("Prośba wysłana.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/{fileId}/grant-access/{targetUserId}")
    public ResponseEntity<String> grantAccess(
            @PathVariable String fileId,
            @PathVariable String targetUserId,
            @AuthenticationPrincipal String ownerUsername) {
        try {
            fileService.grantAccess(fileId, targetUserId, ownerUsername);
            return ResponseEntity.ok("Dostęp został przyznany pomyślnie.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        }
    }

    @DeleteMapping("/{fileId}")
    public ResponseEntity<String> deleteMyFile(@PathVariable String fileId, @AuthenticationPrincipal String username) {
        FileMetadata metadata = fileService.getMetadata(fileId);

        if (!metadata.getOwner().getUsername().equals(username)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("To nie Twój plik!");
        }

        fileService.deleteFile(fileId);
        return ResponseEntity.ok("Plik usunięty.");
    }
}
