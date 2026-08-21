package com.knowsphere.user.controller;

import com.knowsphere.common.dto.ApiResponse;
import com.knowsphere.user.dto.ChangePasswordRequest;
import com.knowsphere.user.dto.ForgotPasswordRequest;
import com.knowsphere.user.dto.LoginRequest;
import com.knowsphere.user.dto.LoginResponse;
import com.knowsphere.user.dto.ProfileResponse;
import com.knowsphere.user.dto.RegisterRequest;
import com.knowsphere.user.dto.ResetPasswordRequest;
import com.knowsphere.user.dto.UpdateProfileRequest;
import com.knowsphere.user.dto.UserResponse;
import com.knowsphere.user.service.UserService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;


    // =========================================================
    // REGISTER
    // =========================================================

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(
            @Valid @RequestBody RegisterRequest request) {

        UserResponse response =
                userService.register(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "User registered successfully",
                        response
                )
        );
    }


    // =========================================================
    // LOGIN
    // =========================================================

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response =
                userService.login(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Login successful",
                        response
                )
        );
    }


    // =========================================================
    // FORGOT PASSWORD
    // =========================================================

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<String>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        userService.forgotPassword(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Password reset email sent successfully",
                        "Please check your email for the password reset link."
                )
        );
    }


    // =========================================================
    // RESET PASSWORD
    // =========================================================

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<String>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        userService.resetPassword(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Password reset successfully",
                        "Your password has been updated. You can now log in."
                )
        );
    }


    // =========================================================
    // GET PROFILE
    // =========================================================

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<ProfileResponse>> getProfile(
            Authentication authentication) {

        ProfileResponse response =
                userService.getProfile(
                        authentication.getName()
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Profile fetched successfully",
                        response
                )
        );
    }


    // =========================================================
    // UPDATE PROFILE
    // =========================================================

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<ProfileResponse>> updateProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request) {

        ProfileResponse response =
                userService.updateProfile(
                        authentication.getName(),
                        request
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Profile updated successfully",
                        response
                )
        );
    }


    // =========================================================
    // CHANGE PASSWORD
    // =========================================================

    @PutMapping("/change-password")
    public ResponseEntity<ApiResponse<String>> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request) {

        userService.changePassword(
                authentication.getName(),
                request
        );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Password changed successfully",
                        "Your password has been updated."
                )
        );
    }


    // =========================================================
    // PING
    // =========================================================

    @GetMapping("/ping")
    public ResponseEntity<ApiResponse<String>> ping() {

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Server is running",
                        "PONG"
                )
        );
    }
}