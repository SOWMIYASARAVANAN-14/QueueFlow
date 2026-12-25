package com.queueflow.service;

import com.queueflow.dto.AuthDtos.ChangePasswordRequest;
import com.queueflow.dto.AuthResponse;
import com.queueflow.dto.LoginRequest;
import com.queueflow.dto.RegisterRequest;
import com.queueflow.entity.Role;
import com.queueflow.entity.RoleEntity;
import com.queueflow.entity.User;
import com.queueflow.exception.ApiException;
import com.queueflow.exception.BadRequestException;
import com.queueflow.exception.ConflictException;
import com.queueflow.repository.RoleRepository;
import com.queueflow.repository.UserRepository;
import com.queueflow.security.JwtService;
import com.queueflow.security.TokenBlacklistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository users;
    @Mock private RoleRepository roles;
    @Mock private JwtService jwt;
    @Mock private TokenBlacklistService blacklist;

    private PasswordEncoder encoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        authService = new AuthService(users, roles, encoder, jwt, blacklist);
    }

    @Test
    void registerAlwaysAssignsCustomerRoleAndHashesPassword() {
        RegisterRequest req = new RegisterRequest("Priya Kumar", "Priya@Example.com", "StrongPass123", "9876543210");
        when(users.existsByEmailIgnoreCase("priya@example.com")).thenReturn(false);
        RoleEntity customerRole = new RoleEntity();
        customerRole.setName("CUSTOMER");
        when(roles.findByName("CUSTOMER")).thenReturn(Optional.of(customerRole));
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwt.generateToken(any(User.class))).thenReturn("mock-jwt");

        AuthResponse res = authService.register(req);

        assertEquals("CUSTOMER", res.role());
        assertEquals("priya@example.com", res.email());
        assertEquals("Bearer", res.tokenType());
        assertEquals("mock-jwt", res.token());
        verify(users).save(argThat(u ->
            u.getRole() == Role.CUSTOMER &&
            !u.getPasswordHash().equals("StrongPass123") &&
            encoder.matches("StrongPass123", u.getPasswordHash())
        ));
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);
        assertThrows(ConflictException.class, () ->
            authService.register(new RegisterRequest("Dup User", "dup@example.com", "StrongPass123", null))
        );
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = new User();
        user.setEmail("u@example.com");
        user.setPasswordHash(encoder.encode("CorrectPass1"));
        user.setActive(true);
        when(users.findByEmailIgnoreCase("u@example.com")).thenReturn(Optional.of(user));

        assertThrows(ApiException.class, () ->
            authService.login(new LoginRequest("u@example.com", "WrongPass999"))
        );
    }

    @Test
    void loginRejectsInactiveUser() {
        User user = new User();
        user.setEmail("inactive@example.com");
        user.setPasswordHash(encoder.encode("StrongPass123"));
        user.setActive(false);
        when(users.findByEmailIgnoreCase("inactive@example.com")).thenReturn(Optional.of(user));

        assertThrows(ApiException.class, () ->
            authService.login(new LoginRequest("inactive@example.com", "StrongPass123"))
        );
    }

    @Test
    void changePasswordRejectsWrongCurrentPassword() {
        User user = new User();
        user.setEmail("u@example.com");
        user.setPasswordHash(encoder.encode("OldPass123"));
        when(users.findByEmailIgnoreCase("u@example.com")).thenReturn(Optional.of(user));

        assertThrows(BadRequestException.class, () ->
            authService.changePassword("u@example.com", new ChangePasswordRequest("WrongOld", "NewPass456"))
        );
    }
}
