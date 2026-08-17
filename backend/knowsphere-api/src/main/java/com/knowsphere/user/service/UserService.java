package com.knowsphere.user.service;

import com.knowsphere.common.exception.BadRequestException;
import com.knowsphere.common.exception.DuplicateResourceException;
import com.knowsphere.common.exception.ResourceNotFoundException;
import com.knowsphere.security.JwtService;
import com.knowsphere.user.dto.ChangePasswordRequest;
import com.knowsphere.user.dto.LoginRequest;
import com.knowsphere.user.dto.LoginResponse;
import com.knowsphere.user.dto.ProfileResponse;
import com.knowsphere.user.dto.RegisterRequest;
import com.knowsphere.user.dto.UpdateProfileRequest;
import com.knowsphere.user.dto.UserResponse;
import com.knowsphere.user.entity.User;
import com.knowsphere.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder encoder;

    public UserService(UserRepository userRepository,
                       JwtService jwtService,
                       PasswordEncoder encoder) {

        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.encoder = encoder;
    }

    // =========================================================
    // REGISTER
    // =========================================================

    public UserResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {

            throw new DuplicateResourceException(
                    "Email already exists"
            );
        }

        User user = new User();

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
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

        User user = userRepository.findByEmail(request.getEmail())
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

        User user = userRepository.findByEmail(email)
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

        User user = userRepository.findByEmail(currentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );

        // Check whether the new email
        // already belongs to another user
        if (!user.getEmail().equals(request.getEmail())
                && userRepository.existsByEmail(
                request.getEmail())) {

            throw new DuplicateResourceException(
                    "Email already exists"
            );
        }

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());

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

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );

        // Verify current password
        if (!encoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new BadRequestException(
                    "Current password is incorrect"
            );
        }

        // Prevent using the same password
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
}