package com.tarakki.organization.security;

import com.tarakki.common.entity.Role;
import com.tarakki.common.security.CurrentMember;
import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.enums.MemberAccountStatus;
import com.tarakki.organization.enums.OrgMemberRole;
import com.tarakki.organization.enums.OrgPermission;
import com.tarakki.organization.repository.OrgMemberRepository;
import com.tarakki.organization.repository.OrganizationRepository;
import com.tarakki.organization.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Evaluates organization-scoped RBAC permissions for the current authenticated member,
 * combining platform-level JWT authorities with per-organization membership/ownership checks.
 */
@Component("access")
@RequiredArgsConstructor
public class OrgAccessEvaluator {

    private final OrganizationRepository organizationRepository;
    private final OrgMemberRepository orgMemberRepository;
    private final RoleRepository roleRepository;

    public boolean hasOrgPermission(Long orgId, String permissionName) {
        if (hasPlatformAuthority(permissionName)) {
            return true;
        }
        if (orgId == null) {
            return false;
        }

        UUID memberId = CurrentMember.require();
        Optional<String> roleName = resolveOrgRoleName(orgId, memberId);
        return roleName.filter(name -> roleHasPermission(name, permissionName)).isPresent();
    }

    public boolean canCreateOrganization() {
        String permissionName = OrgPermission.Names.CAN_CREATE_ORGANIZATION;
        if (hasPlatformAuthority(permissionName)) {
            return true;
        }

        UUID memberId = CurrentMember.require();
        boolean ownsAnyOrg = organizationRepository.existsByOwnerId(memberId);
        if (ownsAnyOrg
                && roleHasPermission(OrgMemberRole.ORG_OWNER.name(), permissionName)) {
            return true;
        }

        List<OrgMember> memberships = orgMemberRepository
                .findByMemberIdAndMemberAccountStatus(memberId, MemberAccountStatus.ACCEPTED);

        // Allow newly authenticated users with no organization yet to create their first org
        // (OrganizationServiceImpl assigns them ORG_OWNER on the created organization).
        if (!ownsAnyOrg && memberships.isEmpty()) {
            return true;
        }

        return memberships.stream()
                .map(OrgMember::getRole)
                .filter(role -> role != null && role.getRoleName() != null)
                .map(Role::getRoleName)
                .distinct()
                .anyMatch(roleName -> roleHasPermission(roleName, permissionName));
    }

    private boolean hasPlatformAuthority(String permissionName) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> permissionName.equals(authority.getAuthority()));
    }

    private Optional<String> resolveOrgRoleName(Long orgId, UUID memberId) {
        if (organizationRepository.existsByOrgIdAndOwnerId(orgId, memberId)) {
            return Optional.of(OrgMemberRole.ORG_OWNER.name());
        }

        return orgMemberRepository
                .findByOrgIdAndMemberIdAndMemberAccountStatus(orgId, memberId, MemberAccountStatus.ACCEPTED)
                .map(OrgMember::getRole)
                .map(Role::getRoleName);
    }

    private boolean roleHasPermission(String roleName, String permissionName) {
        return roleRepository.findWithPermissionsByRoleName(roleName)
                .map(Role::getPermissions)
                .map(permissions -> permissions.stream()
                        .anyMatch(permission -> permissionName.equals(permission.getPermissionName())))
                .orElse(false);
    }
}
