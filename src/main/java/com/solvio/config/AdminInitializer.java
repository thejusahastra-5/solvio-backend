package com.solvio.config;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.solvio.entity.User;
import com.solvio.repository.UserRepository;

@Component
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_BOOTSTRAP_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_BOOTSTRAP_PASSWORD:}")
    private String adminPassword;

    public AdminInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            System.out.println("Admin initialization skipped: credentials not configured.");
            return;
        }

        String email = adminEmail.trim().toLowerCase();

        if (adminPassword.length() < 12) {
            throw new IllegalStateException(
                    "Admin password must contain at least 12 characters.");
        }

        var existingUser = userRepository.findByEmail(email);

        if (existingUser.isPresent()) {
            if (!"ADMIN".equalsIgnoreCase(existingUser.get().getRole())) {
                throw new IllegalStateException(
                        "Admin email already belongs to a non-admin account.");
            }

            System.out.println("Admin account already exists.");
            return;
        }

        User admin = new User();
        admin.setFullName("SOLVIO Administrator");
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole("ADMIN");
        admin.setAuthProvider("LOCAL");
        admin.setIsActive(true);
        admin.setCreatedAt(LocalDateTime.now());

        userRepository.save(admin);

        System.out.println("SOLVIO admin account initialized successfully.");
    }
}