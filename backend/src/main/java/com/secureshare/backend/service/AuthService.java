package com.secureshare.backend.service;

import com.secureshare.backend.dto.CurrentUserResponse;
import com.secureshare.backend.entity.Role;
import com.secureshare.backend.entity.User;
import com.secureshare.backend.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public String register(String username, String rawPassword) {
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Użytkownik o takiej nazwie już istnieje!");
        }

        String hashedPw = passwordEncoder.encode(rawPassword);

        User newUser = new User(username, hashedPw, Role.USER);
        userRepository.save(newUser);

        return "Zarejestrowano pomyślnie użytkownika: " + username;
    }

    public String login(String username, String password) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Nie znaleziono użytkownika!"));

        if (passwordEncoder.matches(password, user.getPasswordHash())) {
            return jwtService.generateToken(user);
        } else {
            throw new RuntimeException("Błędne hasło!");
        }
    }

    public CurrentUserResponse getCurrentUserInfo(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Nie znaleziono użytkownika: " + username));

        return new CurrentUserResponse(
                user.getUsername(),
                user.getRole().name()
        );
    }
}