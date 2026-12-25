package com.queueflow.repository;

import com.queueflow.entity.Role;
import com.queueflow.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleOrderByFullNameAsc(Role role);
    List<User> findByRoleAndActiveTrueOrderByFullNameAsc(Role role);
    long countByRole(Role role);
    long countByActiveTrue();
}
