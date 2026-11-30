package com.tarakki.organization.security;

import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.entity.Permission;
import com.tarakki.organization.entity.Role;
import com.tarakki.organization.enums.MemberAccountStatus;
import com.tarakki.organization.enums.OrgMemberRole;
import com.tarakki.organization.repository.OrgMemberRepository;
import com.tarakki.organization.repository.OrganizationRepository;
import com.tarakki.organization.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Converts a validated JWT into a {@link JwtAuthenticationToken} populated with the member's
 * RBAC role and database-seeded permissions.
 */
@RequiredArgsConstructor
public class RbacJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final List<OrgMemberRole> ROLE_PRECEDENCE = List.of(
            OrgMemberRole.PLATFORM_ADMIN,
            OrgMemberRole.ORG_OWNER,
            OrgMemberRole.ORG_ADMIN,
            OrgMemberRole.ORG_MEMBER
    );

    private final OrganizationRepository organizationRepository;
    private final OrgMemberRepository orgMemberRepository;
    private final RoleRepository roleRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Optional<UUID> memberId = parseMemberId(jwt.getSubject());
        if (memberId.isEmpty()) {
            return new JwtAuthenticationToken(jwt, List.of(), jwt.getSubject());
        }

        Optional<OrgMemberRole> resolvedRole = resolveRole(memberId.get(), jwt);
        if (resolvedRole.isEmpty()) {
            return new JwtAuthenticationToken(jwt, List.of(), jwt.getSubject());
        }

        Collection<GrantedAuthority> authorities = loadAuthorities(resolvedRole.get());
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }

    private Optional<UUID> parseMemberId(String subject) {
        if (subject == null || subject.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(subject));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private Optional<OrgMemberRole> resolveRole(UUID memberId, Jwt jwt) {
        List<OrgMember> memberships = orgMemberRepository
                .findByMemberIdAndMemberAccountStatus(memberId, MemberAccountStatus.ACCEPTED);

        Set<String> memberRoleNames = memberships.stream()
                .map(OrgMember::getRole)
                .filter(role -> role != null && role.getRoleName() != null)
                .map(Role::getRoleName)
                .collect(java.util.stream.Collectors.toSet());

        if (memberRoleNames.contains(OrgMemberRole.PLATFORM_ADMIN.name())
                || OrgMemberRole.PLATFORM_ADMIN.name().equalsIgnoreCase(jwt.getClaimAsString("role"))) {
            return Optional.of(OrgMemberRole.PLATFORM_ADMIN);
        }

        if (organizationRepository.existsByOwnerId(memberId)
                || memberRoleNames.contains(OrgMemberRole.ORG_OWNER.name())) {
            return Optional.of(OrgMemberRole.ORG_OWNER);
        }

        for (OrgMemberRole role : ROLE_PRECEDENCE) {
            if (memberRoleNames.contains(role.name())) {
                return Optional.of(role);
            }
        }

        return Optional.empty();
    }

    private Collection<GrantedAuthority> loadAuthorities(OrgMemberRole roleEnum) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + roleEnum.name()));

        roleRepository.findWithPermissionsByRoleName(roleEnum.name())
                .map(Role::getPermissions)
                .ifPresent(permissions -> permissions.stream()
                        .map(Permission::getPermissionName)
                        .map(SimpleGrantedAuthority::new)
                        .forEach(authorities::add));

        return authorities;
    }
}
