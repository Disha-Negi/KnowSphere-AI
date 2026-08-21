package com.knowsphere.user.service;

import com.knowsphere.common.exception.BadRequestException;
import com.knowsphere.common.exception.DuplicateResourceException;
import com.knowsphere.common.exception.ResourceNotFoundException;
import com.knowsphere.security.JwtService;
import com.knowsphere.user.dto.ChangePasswordRequest;
import com.knowsphere.user.dto.ForgotPasswordRequest;
import com.knowsphere.user.dto.LoginRequest;
import com.knowsphere.user.dto.LoginResponse;
import com.knowsphere.user.dto.ProfileResponse;
import com.knowsphere.user.dto.RegisterRequest;
import com.knowsphere.user.dto.ResetPasswordRequest;
import com.knowsphere.user.dto.UpdateProfileRequest;
import com.knowsphere.user.dto.UserResponse;
import com.knowsphere.user.entity.PasswordResetToken;
import com.knowsphere.user.entity.User;
import com.knowsphere.user.repository.PasswordResetTokenRepository;
import com.knowsphere.user.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder encoder;
    private final EmailService emailService;

    private static final int RESET_TOKEN_EXPIRY_MINUTES = 15;

    public UserService(
            UserRepository userRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            JwtService jwtService,
            PasswordEncoder encoder,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.jwtService = jwtService;
        this.encoder = encoder;
        this.emailService = emailService;
    }

    // =========================================================
    // REGISTER
    // =========================================================

    public UserResponse register(RegisterRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {

            throw new DuplicateResourceException(
                    "Email already exists"
            );
        }

        User user = new User();

        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(
                encoder.encode(request.getPassword())
        );

        User saved = userRepository.save(user);

        return new UserResponse(
                saved.getId(),
                saved.getFullName(),
                saved.getEmail()
        );
    }

    // =========================================================
    // LOGIN
    // =========================================================

    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new BadRequestException(
                                "Invalid email or password"
                        )
                );

        if (!encoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                    "Invalid email or password"
            );
        }

        String token =
                jwtService.generateToken(user.getEmail());

        UserResponse response = new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail()
        );

        return new LoginResponse(
                token,
                response
        );
    }

    // =========================================================
    // GET PROFILE
    // =========================================================

    public ProfileResponse getProfile(String email) {

        String normalizedEmail =
                email.trim().toLowerCase();

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );

        return new ProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail()
        );
    }

    // =========================================================
    // UPDATE PROFILE
    // =========================================================

    public ProfileResponse updateProfile(
            String currentEmail,
            UpdateProfileRequest request) {

        String normalizedCurrentEmail =
                currentEmail.trim().toLowerCase();

        String normalizedNewEmail =
                request.getEmail().trim().toLowerCase();

        User user = userRepository
                .findByEmailIgnoreCase(normalizedCurrentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );

        if (!user.getEmail().equalsIgnoreCase(normalizedNewEmail)
                && userRepository.existsByEmailIgnoreCase(
                normalizedNewEmail)) {

            throw new DuplicateResourceException(
                    "Email already exists"
            );
        }

        user.setFullName(
                request.getFullName().trim()
        );

        user.setEmail(
                normalizedNewEmail
        );

        User updatedUser =
                userRepository.save(user);

        return new ProfileResponse(
                updatedUser.getId(),
                updatedUser.getFullName(),
                updatedUser.getEmail()
        );
    }

    // =========================================================
    // CHANGE PASSWORD
    // =========================================================

    public void changePassword(
            String email,
            ChangePasswordRequest request) {

        String normalizedEmail =
                email.trim().toLowerCase();

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );

        if (!encoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                    "Current password is incorrect"
            );
        }

        if (encoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                    "New password cannot be same as current password"
            );
        }

        user.setPassword(
                encoder.encode(
                        request.getNewPassword()
                )
        );

        userRepository.save(user);
    }

    // =========================================================
    // FORGOT PASSWORD
    // =========================================================

    public void forgotPassword(
            ForgotPasswordRequest request) {

        String email =
                request.getEmail()
                        .trim()
                        .toLowerCase();

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new BadRequestException(
                                "No account exists with this email"
                        )
                );

        /*
         * Delete all previous reset tokens for this user.
         * Only the newest reset request remains valid.
         */
        passwordResetTokenRepository.deleteByUser(user);

        /*
         * Generate a cryptographically secure token.
         */
        SecureRandom secureRandom =
                new SecureRandom();

        byte[] randomBytes =
                new byte[48];

        secureRandom.nextBytes(randomBytes);

        String token =
                Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(randomBytes);

        LocalDateTime expiryTime =
                LocalDateTime.now()
                        .plusMinutes(
                                RESET_TOKEN_EXPIRY_MINUTES
                        );

        PasswordResetToken resetToken =
                new PasswordResetToken(
                        token,
                        user,
                        expiryTime
                );

        passwordResetTokenRepository.save(resetToken);

        /*
         * Send the password reset email.
         */
        emailService.sendPasswordResetEmail(
                user.getEmail(),
                token
        );
    }

    // =========================================================
    // RESET PASSWORD
    // =========================================================

    public void resetPassword(
            ResetPasswordRequest request) {

        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findByToken(request.getToken())
                        .orElseThrow(() ->
                                new BadRequestException(
                                        "Invalid or expired reset link"
                                )
                        );

        if (resetToken.isUsed()) {

            throw new BadRequestException(
                    "This password reset link has already been used"
            );
        }

        if (resetToken.getExpiryTime()
                .isBefore(LocalDateTime.now())) {

            throw new BadRequestException(
                    "This password reset link has expired"
            );
        }

        User user =
                resetToken.getUser();

        /*
         * Prevent using the same password.
         */
        if (encoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                    "New password cannot be same as current password"
            );
        }

        user.setPassword(
                encoder.encode(
                        request.getNewPassword()
                )
        );

        userRepository.save(user);

        /*
         * Mark the token as used.
         */
        resetToken.setUsed(true);

        passwordResetTokenRepository.save(resetToken);
    }
}

