package com.solvio.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.config.JwtService;
import com.solvio.entity.PasswordResetToken;
import com.solvio.entity.ServiceProvider;
import com.solvio.entity.User;
import com.solvio.repository.PasswordResetTokenRepository;
import com.solvio.repository.ServiceProviderRepository;
import com.solvio.repository.UserRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class AuthRecoveryService {

    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final int RESEND_COOLDOWN_SECONDS = 60;
    private static final int MAX_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final ServiceProviderRepository serviceProviderRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NotificationService notificationService;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final ObjectMapper objectMapper;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${solvio.mail.from:no-reply@solvio.local}")
    private String mailFrom;

    @Value("${solvio.oauth.google.client-id:}")
    private String googleClientId;

    public AuthRecoveryService(
            UserRepository userRepository,
            ServiceProviderRepository serviceProviderRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            NotificationService notificationService,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            ObjectMapper objectMapper) {

        this.userRepository = userRepository;
        this.serviceProviderRepository = serviceProviderRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.notificationService = notificationService;
        this.mailSenderProvider = mailSenderProvider;
        this.objectMapper = objectMapper;
    }

    public boolean isEmailDeliveryConfigured() {
        return mailHost != null && !mailHost.isBlank()
                && mailUsername != null && !mailUsername.isBlank()
                && mailSenderProvider.getIfAvailable() != null;
    }

    public boolean isGoogleOAuthConfigured() {
        return googleClientId != null && !googleClientId.isBlank();
    }

    public Map<String, Object> getAuthIntegrationConfig() {
        return Map.of(
                "googleOAuthConfigured", isGoogleOAuthConfigured(),
                "googleClientId", isGoogleOAuthConfigured() ? googleClientId : "",
                "emailOtpConfigured", isEmailDeliveryConfigured()
        );
    }

    /**
     * Generates a single-use 6-digit OTP stored hashed in MySQL.
     * Never reveals whether the supplied email is registered.
     */
    @Transactional
    public Map<String, Object> requestPasswordResetOtp(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();

        var latestOpt = tokenRepository.findTopByEmailOrderByCreatedAtDesc(email);
        if (latestOpt.isPresent()) {
            PasswordResetToken latest = latestOpt.get();
            if (Boolean.FALSE.equals(latest.getUsed())
                    && latest.getCreatedAt() != null
                    && latest.getCreatedAt().plusSeconds(RESEND_COOLDOWN_SECONDS).isAfter(LocalDateTime.now())) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait 60 seconds before requesting another verification code."
                );
            }
        }

        User user = userRepository.findByEmail(email).orElse(null);
        boolean mailConfigured = isEmailDeliveryConfigured();

        if (user != null && Boolean.TRUE.equals(user.getIsActive())) {
            // Invalidate any prior unused tokens for this email
            List<PasswordResetToken> activeTokens = tokenRepository.findByEmailAndUsedFalse(email);
            for (PasswordResetToken old : activeTokens) {
                old.setUsed(true);
                tokenRepository.save(old);
            }

            String otp = String.format("%06d", secureRandom.nextInt(1_000_000));
            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setEmail(email);
            resetToken.setOtpHash(passwordEncoder.encode(otp));
            resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
            resetToken.setAttempts(0);
            resetToken.setUsed(false);
            tokenRepository.save(resetToken);

            if (mailConfigured) {
                sendOtpEmail(email, user.getFullName(), otp);
            }
        }

        return Map.of(
                "message", "If an account exists for that email, a 6-digit verification code has been prepared.",
                "emailDeliveryConfigured", mailConfigured,
                "expiresInMinutes", OTP_EXPIRY_MINUTES
        );
    }

    private void sendOtpEmail(String toEmail, String fullName, String otp) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(toEmail);
        message.setSubject("SOLVIO Password Reset Verification Code");
        message.setText(
                "Hello " + (fullName != null ? fullName : "User") + ",\n\n"
                        + "Your SOLVIO password reset verification code is: " + otp + "\n"
                        + "This code expires in " + OTP_EXPIRY_MINUTES + " minutes.\n\n"
                        + "If you did not request this, please ignore this email.\n"
                        + "SOLVIO — Every Need. One Platform."
        );
        sender.send(message);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public Map<String, Object> resetPasswordWithOtp(String rawEmail, String otp, String newPassword) {
        String email = rawEmail.trim().toLowerCase();

        PasswordResetToken token = tokenRepository.findTopByEmailOrderByCreatedAtDesc(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid or expired verification code."));

        if (Boolean.TRUE.equals(token.getUsed())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "This verification code has already been used.");
        }

        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            token.setUsed(true);
            tokenRepository.save(token);
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Verification code has expired. Please request a new one.");
        }

        if (token.getAttempts() >= MAX_ATTEMPTS) {
            token.setUsed(true);
            tokenRepository.save(token);
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed attempts. Please request a new verification code.");
        }

        if (!passwordEncoder.matches(otp.trim(), token.getOtpHash())) {
            int updatedAttempts = token.getAttempts() + 1;
            token.setAttempts(updatedAttempts);
            if (updatedAttempts >= MAX_ATTEMPTS) {
                token.setUsed(true);
            }
            tokenRepository.save(token);
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid verification code.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid or expired verification code."));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Your account is inactive. Please contact admin.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        token.setUsed(true);
        tokenRepository.save(token);

        notificationService.createNotification(
                user,
                "Password Updated",
                "Your SOLVIO account password was reset successfully.",
                "SECURITY"
        );

        return Map.of("message", "Password reset successful. You may now sign in with your new password.");
    }

    @Transactional
    public Map<String, Object> authenticateWithGoogle(String idToken, String requestedRole) {
        if (!isGoogleOAuthConfigured()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Google Sign-In is pending server configuration (GOOGLE_CLIENT_ID is not set)."
            );
        }

        JsonNode tokenInfo = verifyGoogleIdToken(idToken);
        String audience = tokenInfo.path("aud").asText("");
        String emailVerified = tokenInfo.path("email_verified").asText("false");
        String email = tokenInfo.path("email").asText("").trim().toLowerCase();
        String fullName = tokenInfo.path("name").asText("").trim();

        if (!googleClientId.equals(audience) || !"true".equalsIgnoreCase(emailVerified) || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Google token verification failed."
            );
        }

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            String role = (requestedRole == null || requestedRole.isBlank())
                    ? "CUSTOMER"
                    : requestedRole.trim().toUpperCase();
            if ("PROVIDER".equals(role)) {
                role = "SERVICE_PROVIDER";
            }
            if (!"CUSTOMER".equals(role) && !"SERVICE_PROVIDER".equals(role)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Google registration only supports CUSTOMER or SERVICE_PROVIDER roles."
                );
            }

            user = new User();
            user.setFullName(fullName.isBlank() ? email.split("@")[0] : fullName);
            user.setEmail(email);
            user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            user.setRole(role);
            user.setAuthProvider("GOOGLE");
            user.setIsActive(true);
            user.setCreatedAt(LocalDateTime.now());
            user = userRepository.save(user);

            if ("SERVICE_PROVIDER".equals(role)
                    && !serviceProviderRepository.existsByUserUserId(user.getUserId())) {
                ServiceProvider profile = new ServiceProvider();
                profile.setUser(user);
                profile.setBusinessName(user.getFullName());
                profile.setExperienceYears(0);
                profile.setAvailabilityStatus("AVAILABLE");
                profile.setVerificationStatus("PENDING");
                serviceProviderRepository.save(profile);
            }

            notificationService.createNotification(
                    user,
                    "Welcome to SOLVIO",
                    "Your SOLVIO account has been created with Google Sign-In.",
                    "ACCOUNT"
            );
        } else {
            if (!Boolean.TRUE.equals(user.getIsActive())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Your account is inactive. Please contact admin."
                );
            }
            if ("ADMIN".equals(user.getRole())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Admin accounts must sign in using standard password authentication."
                );
            }
        }

        String jwt = jwtService.generateToken(user.getEmail());

        return Map.of(
                "message", "Google login successful",
                "token", jwt,
                "userId", user.getUserId(),
                "fullName", user.getFullName(),
                "email", user.getEmail(),
                "role", user.getRole()
        );
    }

    private JsonNode verifyGoogleIdToken(String idToken) {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(8))
                    .build();
            String url = "https://oauth2.googleapis.com/tokeninfo?id_token="
                    + URLEncoder.encode(idToken, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Google ID token.");
            }
            return objectMapper.readTree(response.body());
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to verify Google token with identity provider."
            );
        }
    }
}
