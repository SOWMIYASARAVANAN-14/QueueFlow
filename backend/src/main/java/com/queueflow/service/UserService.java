package com.queueflow.service;

import com.queueflow.dto.AuthDtos.CreateUserRequest;
import com.queueflow.dto.AuthDtos.UserSummaryResponse;
import com.queueflow.dto.PageResponse;
import com.queueflow.entity.Role;
import com.queueflow.entity.User;
import com.queueflow.exception.BadRequestException;
import com.queueflow.exception.ConflictException;
import com.queueflow.exception.ResourceNotFoundException;
import com.queueflow.repository.RoleRepository;
import com.queueflow.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, RoleRepository roles, PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
    }

    public PageResponse<UserSummaryResponse> listUsers(String roleStr, Boolean active, String search, int page, int size) {
        Role role = parseRoleNullable(roleStr);
        String term = search == null ? "" : search.trim().toLowerCase();
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (role != null) preds.add(cb.equal(root.get("role"), role));
            if (active != null) preds.add(cb.equal(root.get("active"), active));
            if (!term.isEmpty()) {
                String pattern = "%" + term + "%";
                preds.add(cb.or(
                    cb.like(cb.lower(root.get("fullName")), pattern),
                    cb.like(cb.lower(root.get("email")), pattern)
                ));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Direction.DESC, "createdAt")
        );
        Page<User> result = users.findAll(spec, pageable);
        return new PageResponse<>(
            result.getContent().stream().map(this::toSummary).toList(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isLast()
        );
    }

    public List<UserSummaryResponse> listActiveStaff() {
        return users.findByRoleAndActiveTrueOrderByFullNameAsc(Role.STAFF).stream()
            .map(this::toSummary)
            .toList();
    }

    public List<UserSummaryResponse> listCustomers() {
        return users.findByRoleOrderByFullNameAsc(Role.CUSTOMER).stream()
            .map(this::toSummary)
            .toList();
    }

    public UserSummaryResponse getById(Long id) {
        User u = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return toSummary(u);
    }

    @Transactional
    public UserSummaryResponse createUser(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        Role role = parseRole(request.role());
        User u = new User();
        u.setFullName(request.fullName().trim());
        u.setEmail(email);
        u.setPhone(trimToNull(request.phone()));
        u.setDepartment(trimToNull(request.department()));
        u.setPasswordHash(encoder.encode(request.password()));
        u.setRole(role);
        roles.findByName(role.name()).ifPresent(u::setRoleEntity);
        u.setActive(true);
        u = users.save(u);
        log.info("Admin created user id={} role={} email={}", u.getId(), u.getRole(), u.getEmail());
        return toSummary(u);
    }

    @Transactional
    public UserSummaryResponse updateRole(Long id, String roleStr, User actor) {
        User u = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        Role newRole = parseRole(roleStr);
        if (u.getId().equals(actor.getId()) && newRole != Role.ADMIN) {
            throw new BadRequestException("Administrators cannot remove their own ADMIN role.");
        }
        u.setRole(newRole);
        roles.findByName(newRole.name()).ifPresent(u::setRoleEntity);
        return toSummary(users.save(u));
    }

    @Transactional
    public UserSummaryResponse updateActiveStatus(Long id, boolean active, User actor) {
        User u = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (u.getId().equals(actor.getId()) && !active) {
            throw new BadRequestException("You cannot deactivate your own account.");
        }
        u.setActive(active);
        return toSummary(users.save(u));
    }

    public UserSummaryResponse toSummary(User u) {
        return new UserSummaryResponse(
            u.getId(),
            u.getFullName(),
            u.getEmail(),
            u.getPhone(),
            u.getRole().name(),
            u.getDepartment(),
            u.isActive(),
            u.getCreatedAt()
        );
    }

    private Role parseRole(String value) {
        try {
            return Role.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new BadRequestException("Invalid role. Must be ADMIN, STAFF, or CUSTOMER.");
        }
    }

    private Role parseRoleNullable(String value) {
        if (value == null || value.isBlank()) return null;
        return parseRole(value);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
