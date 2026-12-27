package com.solvio.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.security.Principal;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;

import jakarta.validation.Valid;

import com.solvio.entity.ServiceProvider;
import com.solvio.entity.User;
import com.solvio.dto.LoginRequest;
import com.solvio.dto.ProfileUpdateRequest;
import com.solvio.repository.ServiceProviderRepository;
import com.solvio.repository.UserRepository;
import com.solvio.config.JwtService;
import com.solvio.service.NotificationService;
import com.solvio.service.UserService;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final ServiceProviderRepository serviceProviderRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserService userService;
    private final NotificationService notificationService;

    public UserController(
            UserRepository userRepository,
            ServiceProviderRepository serviceProviderRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            UserService userService,
            NotificationService notificationService) {

        this.userRepository = userRepository;
        this.serviceProviderRepository = serviceProviderRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @PostMapping
    public User addUser(@Valid @RequestBody User user) {

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setCreatedAt(LocalDateTime.now());
        user.setRole("CUSTOMER");
        user.setIsActive(true);

        return userRepository.save(user);
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {

        return userRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody User updatedUser) {

        return userRepository.findById(id)
                .map(user -> {

                    user.setFullName(updatedUser.getFullName());
                    user.setEmail(updatedUser.getEmail());
                    user.setPhone(updatedUser.getPhone());

                    User savedUser = userRepository.save(user);

                    return ResponseEntity.ok(savedUser);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteUser(@PathVariable Long id) {

        if (userRepository.existsById(id)) {

            userRepository.deleteById(id);

            return ResponseEntity.ok("User deleted successfully");
        }

        return ResponseEntity.notFound().build();
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(
            @Valid @RequestBody User user) {

        String normalizedEmail = user.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email already registered"));
        }

        String requestedRole = user.getRole() == null || user.getRole().isBlank()
                ? "CUSTOMER"
                : user.getRole().trim().toUpperCase();

        if ("PROVIDER".equals(requestedRole)) {
            requestedRole = "SERVICE_PROVIDER";
        }

        if ("ADMIN".equals(requestedRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Admin accounts cannot be self-registered"));
        }

        if (!requestedRole.equals("CUSTOMER")
                && !requestedRole.equals("SERVICE_PROVIDER")
                && !requestedRole.equals("SELLER")
                && !requestedRole.equals("OWNER")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Unsupported account role: " + requestedRole));
        }

        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setCreatedAt(LocalDateTime.now());
        user.setRole(requestedRole);
        user.setAuthProvider("LOCAL");
        user.setIsActive(true);

        User savedUser = userRepository.save(user);

        if ("SERVICE_PROVIDER".equals(requestedRole)
                && !serviceProviderRepository.existsByUserUserId(savedUser.getUserId())) {
            ServiceProvider providerProfile = new ServiceProvider();
            providerProfile.setUser(savedUser);
            providerProfile.setBusinessName(savedUser.getFullName());
            providerProfile.setServiceLocation(savedUser.getCity());
            providerProfile.setExperienceYears(0);
            providerProfile.setAvailabilityStatus("AVAILABLE");
            providerProfile.setVerificationStatus("PENDING");
            serviceProviderRepository.save(providerProfile);
        }

        notificationService.createNotification(
                savedUser,
                "Welcome to SOLVIO",
                "Your SOLVIO account is ready. Explore local services, requests, and bookings in one platform.",
                "ACCOUNT"
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(savedUser);
    }

    @PostMapping("/login")
    public ResponseEntity<?> loginUser(
            @RequestBody LoginRequest request) {

        if (request.getEmail() == null || request.getPassword() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "Email and password are required"));
        }

        User user = userRepository.findByEmail(request.getEmail().trim().toLowerCase())
                .orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Your account is inactive. Please contact admin."));
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }

        String token = jwtService.generateToken(user.getEmail());

        return ResponseEntity.ok(
                Map.of(
                        "message", "Login successful",
                        "token", token,
                        "userId", user.getUserId(),
                        "fullName", user.getFullName(),
                        "email", user.getEmail(),
                        "role", user.getRole()
                )
        );
    }

    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile(Principal principal) {

        User user = userService.getUserProfile(principal.getName());

        return ResponseEntity.ok(user);
    }

    @PutMapping("/me")
    public ResponseEntity<?> updateMyProfile(
            Principal principal,
            @Valid @RequestBody ProfileUpdateRequest updatedUser) {

        User user = userService.updateUserProfile(
                principal.getName(), updatedUser);

        return ResponseEntity.ok(user);
    }
}
