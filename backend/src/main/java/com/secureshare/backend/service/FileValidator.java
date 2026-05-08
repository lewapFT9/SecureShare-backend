package com.secureshare.backend.service;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@Component
public class FileValidator {

    private static final List<String> ALLOWED_MIME_TYPES = List.of(
            "application/pdf",
            "text/plain",
            "image/jpeg",
            "image/png",
            "audio/mpeg",
            "video/mp4"
    );

    public void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Plik nie może być pusty.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Niedozwolony typ pliku! System akceptuje tylko: PDF, TXT, JPG, PNG, MP3, MP4. Wykryto: " + contentType);
        }
    }
}