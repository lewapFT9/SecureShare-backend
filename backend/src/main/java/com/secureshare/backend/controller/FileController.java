package com.secureshare.backend.controller;

import com.secureshare.backend.dto.FileResponse;
import com.secureshare.backend.dto.PermissionRequestResponse;
import com.secureshare.backend.dto.UserPublicDto;
import com.secureshare.backend.entity.AccessLevel;
import com.secureshare.backend.entity.FileMetadata;
import com.secureshare.backend.entity.User;
import com.secureshare.backend.repository.UserRepository;
import com.secureshare.backend.service.FileService;
import com.secureshare.backend.service.FileValidator;
import com.secureshare.backend.service.MinioService;
import com.secureshare.backend.service.VirusTotalService;
import org.springframework.boot.actuate.web.exchanges.HttpExchange;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.security.Principal;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final MinioService minioService;
    private final FileValidator fileValidator;
    private final VirusTotalService virusTotalService;
    private final FileService fileService;
    private final UserRepository userRepository;

    public FileController(MinioService minioService, FileValidator fileValidator, VirusTotalService virusTotalService, FileService fileService, UserRepository userRepository) {
        this.minioService = minioService;
        this.fileValidator = fileValidator;
        this.virusTotalService = virusTotalService;
        this.fileService = fileService;
        this.userRepository = userRepository;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "PUBLIC") AccessLevel accessLevel,
            @RequestParam(defaultValue = "false") boolean isPublic,
            @AuthenticationPrincipal String username) {
        try {
            fileValidator.validateFile(file);
            virusTotalService.scanFile(file);

            String storedName = minioService.uploadFile(file, username, accessLevel, isPublic);

            return ResponseEntity.ok("Plik zapisany. Widoczny dla innych: " + isPublic);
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

    @GetMapping("/my-files")
    public ResponseEntity<List<FileResponse>> getMyFiles(Principal principal) {
        String tokenUsername = principal.getName();
        System.out.println("=== DEBUG: Wyciągnięto z tokena: [" + tokenUsername + "] ===");

        User owner = userRepository.findByUsername(tokenUsername)
                .orElseThrow(() -> new RuntimeException("Nie znaleziono użytkownika. Wartość z tokena to: '" + tokenUsername + "'"));

        List<FileResponse> myFiles = fileService.getAllFilesByOwner(owner.getUsername());
        return ResponseEntity.ok(myFiles);
    }

    @GetMapping("/search/{username}")
    public ResponseEntity<?> searchUser(@PathVariable String username) {
        Optional<User> userOpt = userRepository.findByUsername(username);

        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Nie znaleziono użytkownika o podanym loginie");
        }

        User user = userOpt.get();
        return ResponseEntity.ok(new UserPublicDto(user.getId(), user.getUsername()));
    }

    @GetMapping("/{username}/files")
    public ResponseEntity<List<FileResponse>> getUserPublicFiles(@PathVariable String username) {
        Optional<User> userOpt = userRepository.findByUsername(username);

        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        List<FileResponse> publicFiles = fileService.getPublicFilesByOwner(userOpt.get().getUsername());
        return ResponseEntity.ok(publicFiles);
    }

    @GetMapping("/public")
    public ResponseEntity<List<FileResponse>> getPublicFiles() {
        List<FileResponse> publicFiles = fileService.getAllPublicFiles();
        return ResponseEntity.ok(publicFiles);
    }

    @GetMapping("/shared-with-me")
    public ResponseEntity<List<FileResponse>> getSharedWithMe(Principal principal) {
        String username = principal.getName();
        List<FileResponse> sharedFiles = fileService.getFilesSharedWithMe(username);
        return ResponseEntity.ok(sharedFiles);
    }

    @GetMapping("/pending-requests")
    public ResponseEntity<List<PermissionRequestResponse>> getPendingRequests(Principal principal) {
        String username = principal.getName();
        List<PermissionRequestResponse> requests = fileService.getPendingRequestsForMyFiles(username);
        return ResponseEntity.ok(requests);
    }

}
