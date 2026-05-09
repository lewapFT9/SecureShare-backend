# SecureShare Backend

## Opis projektu
SecureShare Backend to bezpieczna aplikacja serwerowa (API) służąca do zarządzania plikami i udostępniania ich. Projekt został napisany w języku **Java 17+** z wykorzystaniem frameworka **Spring Boot**. Głównym celem aplikacji jest zapewnienie maksymalnego bezpieczeństwa wgrywanych plików poprzez ich szyfrowanie, weryfikację antywirusową oraz precyzyjne zarządzanie uprawnieniami (RBAC, poziomy dostępu).

## Architektura i technologie
- **Framework:** Spring Boot (Spring Web, Spring Security, Spring Data JPA)
- **Baza danych:** PostgreSQL (przechowywanie metadanych plików i użytkowników)
- **Storage:** MinIO (przechowywanie fizycznych, zaszyfrowanych plików na wzór Amazon S3)
- **Bezpieczeństwo:** 
  - Tokeny JWT do uwierzytelniania
  - Szyfrowanie plików w locie (algorytm AES)
  - Integracja z VirusTotal API do skanowania plików pod kątem malware (po hashu SHA-256)
- **Architektura:** Warstwowa (Controllers, Services, Repositories, Entities, DTOs)

## Funkcjonalności
1. **Autoryzacja i autentykacja:** Rejestracja użytkowników, logowanie oparte na JWT oraz system ról (GUEST, USER, MODERATOR, ADMIN).
2. **Zarządzanie plikami:** Wgrywanie, walidacja typu MIME, pobieranie.
3. **Poziomy dostępu do plików:** PUBLIC (publiczne), REGISTERED_ONLY (tylko dla zalogowanych), PRIVATE_REQUEST (dostęp na życzenie).
4. **Zarządzanie uprawnieniami:** Możliwość poproszenia o dostęp do prywatnego pliku (`request-access`) oraz przyznania tego dostępu przez właściciela (`grant-access`).
5. **Panel Administratora:** Przeglądanie użytkowników i zmiana ich ról.
