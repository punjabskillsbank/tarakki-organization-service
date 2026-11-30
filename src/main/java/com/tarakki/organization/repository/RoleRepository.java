package com.tarakki.organization.repository;

import com.tarakki.organization.entity.Role;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByRoleName(String roleName);

    @EntityGraph(attributePaths = "permissions")
    Optional<Role> findWithPermissionsByRoleName(String roleName);
}
