package com.secureshare.backend.controller;

import com.secureshare.backend.dto.UserResponse;
import com.secureshare.backend.entity.User;
import com.secureshare.backend.repository.UserRepository;
import com.secureshare.backend.service.FileService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.secureshare.backend.dto.RoleUpdateRequest;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final FileService fileService;

    public AdminController(UserRepository userRepository, FileService fileService) {
        this.userRepository = userRepository;
        this.fileService = fileService;
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        List<UserResponse> users = userRepository.findAll().stream()
                .map(user -> new UserResponse(user.getId(), user.getUsername(), user.getRole()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    @PutMapping("/users/{userId}/role")
    public ResponseEntity<String> changeUserRole(
            @PathVariable String userId,
            @RequestBody RoleUpdateRequest request
    ) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Nie znaleziono użytkownika"));

        user.setRole(request.newRole());
        userRepository.save(user);

        return ResponseEntity.ok("Rola użytkownika " + user.getUsername() + " została zmieniona na: " + request.newRole());
    }

    @DeleteMapping("/files/{fileId}")
    public ResponseEntity<String> deleteFileAsAdmin(@PathVariable String fileId) {
        fileService.deleteFile(fileId);
        return ResponseEntity.ok("Plik został usunięty przez administratora.");
    }
}