package com.queueflow.dto;

public record UserProfileResponse(
    Long id,
    String fullName,
    String email,
    String phone,
    String role,
    String department,
    boolean active
) {}
