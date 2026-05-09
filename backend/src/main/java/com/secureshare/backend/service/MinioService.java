package com.secureshare.backend.service;

import com.secureshare.backend.entity.FileMetadata;
import com.secureshare.backend.entity.User;
import com.secureshare.backend.repository.FileRepository;
import com.secureshare.backend.repository.UserRepository;
import io.minio.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.secureshare.backend.entity.AccessLevel;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.UUID;

@Service
public class MinioService {

    private final MinioClient minioClient;
    private final FileRepository fileRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;

    @Value("${minio.bucket.name}")
    private String bucketName;

    public MinioService(MinioClient minioClient,
                        FileRepository fileRepository,
                        UserRepository userRepository,
                        EncryptionService encryptionService) {
        this.minioClient = minioClient;
        this.fileRepository = fileRepository;
        this.userRepository = userRepository;
        this.encryptionService = encryptionService;
    }

    public String uploadFile(MultipartFile file, String username, AccessLevel accessLevel, boolean isPublic) throws Exception {
        User owner = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Nie znaleziono użytkownika: " + username));

        boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!found) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
        }

        byte[] originalBytes = file.getBytes();
        byte[] encryptedBytes = encryptionService.encrypt(originalBytes);

        String storedFilename = UUID.randomUUID().toString();

        try (ByteArrayInputStream bais = new ByteArrayInputStream(encryptedBytes)) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(storedFilename)
                            .stream(bais, encryptedBytes.length, -1)
                            .contentType("application/octet-stream")
                            .build()
            );
        }

        FileMetadata metadata = new FileMetadata();
        metadata.setOriginalFilename(file.getOriginalFilename());
        metadata.setStoredFilename(storedFilename);
        metadata.setSize(file.getSize());
        metadata.setContentType(file.getContentType());
        metadata.setOwner(owner);
        metadata.setAccessLevel(accessLevel);
        metadata.setPublic(isPublic);

        fileRepository.save(metadata);
        return storedFilename;
    }

    public byte[] downloadFile(String storedFilename) throws Exception {
        try (InputStream stream = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucketName)
                        .object(storedFilename)
                        .build())) {
            return stream.readAllBytes();
        }
    }

    public void removeFileFromMinio(String storedFilename) throws Exception {
        minioClient.removeObject(
                RemoveObjectArgs.builder()
                        .bucket(bucketName)
                        .object(storedFilename)
                        .build()
        );
        System.out.println("DEBUG: Plik " + storedFilename + " usunięty z MinIO.");
    }
}