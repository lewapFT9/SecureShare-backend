package com.secureshare.backend.service;

import com.secureshare.backend.dto.FileResponse;
import com.secureshare.backend.dto.PermissionRequestResponse;
import com.secureshare.backend.entity.*;
import com.secureshare.backend.repository.FileRepository;
import com.secureshare.backend.repository.FilePermissionRepository;
import com.secureshare.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FileService {

    private final FileRepository fileRepository;
    private final FilePermissionRepository permissionRepository;
    private final MinioService minioService;
    private final EncryptionService encryptionService;
    private final UserRepository userRepository;
    private final  FilePermissionRepository filePermissionRepository;

    public FileService(FileRepository fileRepository,
                       FilePermissionRepository permissionRepository,
                       MinioService minioService,
                       EncryptionService encryptionService, UserRepository userRepository, FilePermissionRepository filePermissionRepository) {
        this.fileRepository = fileRepository;
        this.permissionRepository = permissionRepository;
        this.minioService = minioService;
        this.encryptionService = encryptionService;
        this.userRepository = userRepository;
        this.filePermissionRepository = filePermissionRepository;
    }

    public byte[] getDecryptedFile(String fileId, String currentUsername) throws Exception {
        FileMetadata metadata = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("Nie znaleziono pliku"));

        String ownerName = metadata.getOwner().getUsername();

        if (currentUsername != null && ownerName.equals(currentUsername)) {
            return downloadAndDecrypt(metadata);
        }

        if (metadata.getAccessLevel() == AccessLevel.PUBLIC) {
            return downloadAndDecrypt(metadata);
        }

        if (currentUsername == null) {
            throw new RuntimeException("Musisz się zalogować, aby zobaczyć ten plik.");
        }

        User currentUser = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new RuntimeException("Użytkownik nie istnieje"));

        if (currentUser.getRole() == Role.ADMIN) {
            System.out.println("DEBUG: Użytkownik to ADMIN. Pobieram plik bez sprawdzania uprawnień!");
            return downloadAndDecrypt(metadata);
        }
        if (metadata.getAccessLevel() == AccessLevel.REGISTERED_ONLY) {
            return downloadAndDecrypt(metadata);
        }

        if (metadata.getAccessLevel() == AccessLevel.PRIVATE_REQUEST) {
            boolean hasPermission = permissionRepository.existsByFileIdAndUserIdAndGranted(fileId, currentUser.getId(), true);

            if (!hasPermission) {
                throw new RuntimeException("Brak uprawnień właściciela.");
            }
        }

        return downloadAndDecrypt(metadata);
    }

    private byte[] downloadAndDecrypt(FileMetadata metadata) throws Exception {
        byte[] encryptedData = minioService.downloadFile(metadata.getStoredFilename());
        return encryptionService.decrypt(encryptedData);
    }

    public FileMetadata getMetadata(String fileId) {
        return fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("Nie znaleziono metadanych dla ID: " + fileId));
    }

    public void requestAccess(String fileId, String username) {
        FileMetadata file = fileRepository.findById(fileId).orElseThrow();
        User user = userRepository.findByUsername(username).orElseThrow();

        FilePermission permission = new FilePermission(file, user, false);
        permissionRepository.save(permission);
    }

    public void grantAccess(String fileId, String targetUserId, String ownerUsername) {
        FileMetadata file = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("Plik nie istnieje"));

        if (!file.getOwner().getUsername().equals(ownerUsername)) {
            throw new RuntimeException("Nie jesteś właścicielem tego pliku!");
        }

        FilePermission permission = permissionRepository.findByFileIdAndUserId(fileId, targetUserId)
                .orElseThrow(() -> new RuntimeException("Nie znaleziono prośby o dostęp dla tego identyfikatora użytkownika"));

        permission.setGranted(true);
        permissionRepository.save(permission);
    }

    @Transactional
    public void deleteFile(String fileId) {
        FileMetadata metadata = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("Nie znaleziono pliku o ID: " + fileId));

        try {
            minioService.removeFileFromMinio(metadata.getStoredFilename());

            permissionRepository.deleteByFileId(fileId);

            fileRepository.delete(metadata);

            System.out.println("DEBUG: Plik i metadane pomyślnie usunięte.");
        } catch (Exception e) {
            throw new RuntimeException("Błąd podczas usuwania pliku: " + e.getMessage());
        }
    }

    public List<FileResponse> getAllFilesByOwner(String username) {
        List<FileMetadata> files = fileRepository.findAllByOwnerUsername(username);

        return files.stream()
                .map(file -> new FileResponse(
                        file.getId(),
                        file.getOriginalFilename(),
                        username
                ))
                .toList();
    }

    public List<FileResponse> getPublicFilesByOwner(String username) {
        List<FileMetadata> files = fileRepository.findAllByOwnerUsernameAndIsPublicTrue(username);
        return files.stream()
                .map(file -> new FileResponse(
                        file.getId(),
                        file.getOriginalFilename(),
                        username
                ))
                .toList();
    }

    public List<FileResponse> getAllPublicFiles() {
        // Używamy nowego, podwójnie zabezpieczonego zapytania
        List<FileMetadata> publicFiles = fileRepository.findAllByIsPublicTrueAndAccessLevel(AccessLevel.PUBLIC);

        return publicFiles.stream()
                .map(file -> new FileResponse(
                        file.getId(),
                        file.getOriginalFilename(),
                        file.getOwner().getUsername()
                ))
                .toList();
    }

    public List<FileResponse> getFilesSharedWithMe(String myUsername) {
        // Używamy zmienionej metody z repozytorium (UserUsername)
        List<FilePermission> myPermissions = filePermissionRepository
                .findAllByUserUsernameAndGrantedTrue(myUsername);

        return myPermissions.stream()
                .map(FilePermission::getFile)
                .map(file -> new FileResponse(
                        file.getId(),
                        file.getOriginalFilename(), // Poprawione
                        file.getOwner().getUsername()
                ))
                .toList();
    }

    public List<PermissionRequestResponse> getPendingRequestsForMyFiles(String myUsername) {
        // Szukamy po ownerUsername
        List<FilePermission> pendingRequests = filePermissionRepository
                .findAllByFileOwnerUsernameAndGrantedFalse(myUsername);

        return pendingRequests.stream()
                .map(permission -> new PermissionRequestResponse(
                        permission.getId(),
                        permission.getFile().getId(),
                        permission.getFile().getOriginalFilename(), // Poprawione
                        permission.getUser().getUsername() // Zmienione z getRequester() na getUser()
                ))
                .toList();
    }
}