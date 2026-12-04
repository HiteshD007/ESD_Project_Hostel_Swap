package com.example.esd.repository;

import com.example.esd.entity.Role;
import com.example.esd.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByRollNoIgnoreCase(String rollNo);
    Optional<User> findByEmailIgnoreCase(String email);
    long countByRole(Role role);

    /** Students still on a generated password (never signed in and changed it). */
    List<User> findByRoleAndMustChangePasswordTrueOrderByRollNo(Role role);

    long countByRoleAndMustChangePasswordTrue(Role role);
}
