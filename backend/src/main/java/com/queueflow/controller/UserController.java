package com.queueflow.controller;

import com.queueflow.dto.AuthDtos.CreateUserRequest;
import com.queueflow.dto.AuthDtos.UpdateUserRoleRequest;
import com.queueflow.dto.AuthDtos.UpdateUserStatusRequest;
import com.queueflow.dto.AuthDtos.UserSummaryResponse;
import com.queueflow.dto.PageResponse;
import com.queueflow.security.CurrentUserService;
import com.queueflow.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Users & Staff", description = "Admin user management and staff/customer directory endpoints")
public class UserController {

    private final UserService userService;
    private final CurrentUserService currentUser;

    public UserController(UserService userService, CurrentUserService currentUser) {
        this.userService = userService;
        this.currentUser = currentUser;
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Search and paginate all users (ADMIN)")
    public PageResponse<UserSummaryResponse> listUsers(
        @RequestParam(required = false) String role,
        @RequestParam(required = false) Boolean active,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return userService.listUsers(role, active, search, page, size);
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "Get user summary by ID (ADMIN/STAFF)")
    public UserSummaryResponse getUser(@PathVariable Long id) {
        return userService.getById(id);
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new STAFF, ADMIN, or CUSTOMER account (ADMIN)")
    public UserSummaryResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return userService.createUser(request);
    }

    @PatchMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a user's role (ADMIN)")
    public UserSummaryResponse updateRole(@PathVariable Long id, @Valid @RequestBody UpdateUserRoleRequest request) {
        return userService.updateRole(id, request.role(), currentUser.requireCurrentUser());
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activate or deactivate a user account (ADMIN)")
    public UserSummaryResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateUserStatusRequest request) {
        return userService.updateActiveStatus(id, request.active(), currentUser.requireCurrentUser());
    }

    @GetMapping("/staff")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "List active staff members (ADMIN/STAFF)")
    public List<UserSummaryResponse> listStaff() {
        return userService.listActiveStaff();
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @Operation(summary = "List registered customers (ADMIN/STAFF)")
    public List<UserSummaryResponse> listCustomers() {
        return userService.listCustomers();
    }
}
