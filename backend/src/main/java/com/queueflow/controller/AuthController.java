package com.queueflow.controller;

import com.queueflow.dto.AuthDtos.ChangePasswordRequest;
import com.queueflow.dto.AuthDtos.UpdateProfileRequest;
import com.queueflow.dto.AuthResponse;
import com.queueflow.dto.LoginRequest;
import com.queueflow.dto.RegisterRequest;
import com.queueflow.dto.UserProfileResponse;
import com.queueflow.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Registration, login, logout, profile, and password management")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new CUSTOMER account")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and receive a JWT access token")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    @Operation(summary = "Log out and invalidate the current JWT token")
    public Map<String, String> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        authService.logout(authHeader);
        return Map.of("message", "Signed out successfully.");
    }

    @GetMapping("/me")
    @Operation(summary = "Get the currently authenticated user's profile")
    public UserProfileResponse me(Authentication authentication) {
        return authService.profile(authentication.getName());
    }

    @PutMapping("/me")
    @Operation(summary = "Update current user profile")
    public UserProfileResponse updateProfile(
        Authentication authentication,
        @Valid @RequestBody UpdateProfileRequest request
    ) {
        return authService.updateProfile(authentication.getName(), request);
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change current user password")
    public Map<String, String> changePassword(
        Authentication authentication,
        @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(authentication.getName(), request);
        return Map.of("message", "Password updated successfully.");
    }
}
