package com.secureshare.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class VirusTotalService {

    @Value("${virustotal.api.key}")
    private String apiKey;

    @Value("${virustotal.url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public void scanFile(MultipartFile file) throws Exception {
        String fileHash = calculateSHA256(file);

        HttpHeaders headers = new HttpHeaders();
        headers.set("x-apikey", apiKey);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl + fileHash,
                    HttpMethod.GET,
                    entity,
                    String.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                if (response.getBody() != null && response.getBody().contains("\"malicious\":")) {
                    if (isMalicious(response.getBody())) {
                        throw new RuntimeException("ZAGROŻENIE! VirusTotal wykrył wirusa w tym pliku.");
                    }
                }
            }
        } catch (org.springframework.web.client.HttpClientErrorException.NotFound e) {
            System.out.println("VirusTotal nie zna tego pliku. Uznajemy za bezpieczny lub nowo przesłany.");
        }
    }

    private String calculateSHA256(MultipartFile file) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(file.getBytes());
        return HexFormat.of().formatHex(hash);
    }

    private boolean isMalicious(String jsonResponse) {
        return jsonResponse.contains("\"malicious\": 0") == false;
    }
}