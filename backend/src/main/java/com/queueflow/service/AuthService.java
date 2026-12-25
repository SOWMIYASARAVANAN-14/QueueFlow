package com.queueflow.service;

import com.queueflow.dto.AuthDtos.ChangePasswordRequest;
import com.queueflow.dto.AuthDtos.UpdateProfileRequest;
import com.queueflow.dto.AuthResponse;
import com.queueflow.dto.LoginRequest;
import com.queueflow.dto.RegisterRequest;
import com.queueflow.dto.UserProfileResponse;
import com.queueflow.entity.Role;
import com.queueflow.entity.User;
import com.queueflow.exception.ApiException;
import com.queueflow.exception.BadRequestException;
import com.queueflow.exception.ConflictException;
import com.queueflow.exception.ResourceNotFoundException;
import com.queueflow.repository.RoleRepository;
import com.queueflow.repository.UserRepository;
import com.queueflow.security.JwtService;
import com.queueflow.security.TokenBlacklistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final TokenBlacklistService tokenBlacklist;

    public AuthService(
        UserRepository users,
        RoleRepository roles,
        PasswordEncoder encoder,
        JwtService jwt,
        TokenBlacklistService tokenBlacklist
    ) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.jwt = jwt;
        this.tokenBlacklist = tokenBlacklist;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(trimToNull(request.phone()));
        user.setPasswordHash(encoder.encode(request.password()));
        // Public registration can ONLY create CUSTOMER accounts.
        user.setRole(Role.CUSTOMER);
        roles.findByName(Role.CUSTOMER.name()).ifPresent(user::setRoleEntity);
        user.setActive(true);
        user = users.save(user);
        log.info("Registered new customer account id={} email={}", user.getId(), user.getEmail());
        return authResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated. Please contact an administrator.");
        }
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        log.info("User logged in id={} role={}", user.getId(), user.getRole());
        return authResponse(user);
    }

    public void logout(String bearerHeader) {
        if (bearerHeader != null && bearerHeader.startsWith("Bearer ")) {
            String token = bearerHeader.substring(7).trim();
            if (jwt.isValid(token)) {
                tokenBlacklist.blacklist(token, jwt.extractExpiration(token));
            }
        }
    }

    public UserProfileResponse profile(String email) {
        User user = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return toProfile(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.setFullName(request.fullName().trim());
        user.setPhone(trimToNull(request.phone()));
        if (user.getRole() != Role.CUSTOMER) {
            user.setDepartment(trimToNull(request.department()));
        }
        user = users.save(user);
        return toProfile(user);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (!encoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (encoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from your current password.");
        }
        user.setPasswordHash(encoder.encode(request.newPassword()));
        users.save(user);
        log.info("Password changed for user id={}", user.getId());
    }

    private AuthResponse authResponse(User user) {
        return new AuthResponse(
            jwt.generateToken(user),
            "Bearer",
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole().name()
        );
    }

    public UserProfileResponse toProfile(User user) {
        return new UserProfileResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getPhone(),
            user.getRole().name(),
            user.getDepartment(),
            user.isActive()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
