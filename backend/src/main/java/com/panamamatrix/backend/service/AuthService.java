package com.panamamatrix.backend.service;

import com.panamamatrix.backend.dto.AuthDtos.*;
import com.panamamatrix.backend.entity.PasswordResetTokenEntity;
import com.panamamatrix.backend.entity.RefreshTokenEntity;
import com.panamamatrix.backend.entity.UserEntity;
import com.panamamatrix.backend.repository.PasswordResetTokenRepository;
import com.panamamatrix.backend.repository.RefreshTokenRepository;
import com.panamamatrix.backend.repository.UserRepository;
import com.panamamatrix.backend.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long refreshTokenExpirationMs;
    private final long resetTokenExpirationMs;
    private final boolean mailConfigured;
    private final boolean exposeDevResetToken;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${panama.security.refresh-token-expiration-ms:604800000}") long refreshTokenExpirationMs,
            @Value("${panama.security.reset-token-expiration-ms:900000}") long resetTokenExpirationMs,
            @Value("${panama.mail.configured:false}") boolean mailConfigured,
            @Value("${panama.mail.expose-dev-reset-token:false}") boolean exposeDevResetToken) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
        this.resetTokenExpirationMs = resetTokenExpirationMs;
        this.mailConfigured = mailConfigured;
        this.exposeDevResetToken = exposeDevResetToken;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        UserEntity user = new UserEntity();
        user.setFullName(req.fullName.trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password));
        user.setRole("USER");
        if (req.preferredCurrency != null && !req.preferredCurrency.isBlank()) {
            user.setPreferredCurrency(req.preferredCurrency.trim().toUpperCase());
        }
        user = userRepository.save(user);

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        UserEntity user = userRepository.findByEmailIgnoreCase(req.email.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        if (!passwordEncoder.matches(req.password, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest req) {
        String hash = JwtService.sha256Hex(req.refreshToken.trim());
        RefreshTokenEntity stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token."));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired or revoked.");
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
        return issueTokens(stored.getUser());
    }

    @Transactional
    public void logout(RefreshRequest req) {
        if (req == null || req.refreshToken == null || req.refreshToken.isBlank()) return;
        String hash = JwtService.sha256Hex(req.refreshToken.trim());
        refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
            rt.setRevoked(true);
            refreshTokenRepository.save(rt);
        });
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String email) {
        UserEntity user = findByEmailOrThrow(email);
        return toProfile(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(String email, UpdateProfileRequest req) {
        UserEntity user = findByEmailOrThrow(email);
        user.setFullName(req.fullName.trim());
        if (req.preferredCurrency != null && !req.preferredCurrency.isBlank()) {
            user.setPreferredCurrency(req.preferredCurrency.trim().toUpperCase());
        }
        if (req.indianGrouping != null) {
            user.setIndianGrouping(req.indianGrouping);
        }
        user = userRepository.save(user);
        return toProfile(user);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest req) {
        UserEntity user = findByEmailOrThrow(email);
        if (!passwordEncoder.matches(req.currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword));
        userRepository.save(user);
        refreshTokenRepository.deleteByUser(user);
    }

    @Transactional
    public PasswordResetRequestResponse requestPasswordReset(PasswordResetRequest req) {
        PasswordResetRequestResponse resp = new PasswordResetRequestResponse();
        resp.emailDeliveryConfigured = mailConfigured;

        UserEntity user = userRepository.findByEmailIgnoreCase(req.email.trim()).orElse(null);
        if (user == null) {
            resp.message = "If an account exists for this email, a reset token has been generated.";
            return resp;
        }

        String rawToken = JwtService.generateOpaqueToken();
        PasswordResetTokenEntity entity = new PasswordResetTokenEntity();
        entity.setUser(user);
        entity.setTokenHash(JwtService.sha256Hex(rawToken));
        entity.setExpiresAt(Instant.now().plusMillis(resetTokenExpirationMs));
        resetTokenRepository.save(entity);

        if (!mailConfigured) {
            resp.message = "Email delivery (SMTP) is not configured on this server. Configure spring.mail.* and PANAMA_MAIL_CONFIGURED=true for email delivery.";
            if (exposeDevResetToken) {
                resp.devResetToken = rawToken;
            }
        } else {
            resp.message = "Password reset instructions sent.";
        }
        return resp;
    }

    @Transactional
    public void confirmPasswordReset(PasswordResetConfirmRequest req) {
        String hash = JwtService.sha256Hex(req.resetToken.trim());
        PasswordResetTokenEntity entity = resetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or unknown reset token."));

        if (entity.isUsed() || entity.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reset token has expired or already been used.");
        }

        entity.setUsed(true);
        resetTokenRepository.save(entity);

        UserEntity user = entity.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.newPassword));
        userRepository.save(user);
        refreshTokenRepository.deleteByUser(user);
    }

    private AuthResponse issueTokens(UserEntity user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        String rawRefresh = JwtService.generateOpaqueToken();

        RefreshTokenEntity rt = new RefreshTokenEntity();
        rt.setUser(user);
        rt.setTokenHash(JwtService.sha256Hex(rawRefresh));
        rt.setExpiresAt(Instant.now().plusMillis(refreshTokenExpirationMs));
        refreshTokenRepository.save(rt);

        return new AuthResponse(accessToken, rawRefresh, jwtService.getAccessTokenExpirationMs(), toProfile(user));
    }

    private UserEntity findByEmailOrThrow(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private static UserProfileResponse toProfile(UserEntity user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getPreferredCurrency(),
                user.isIndianGrouping());
    }
}
