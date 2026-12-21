package com.tarakki.organization.security;

import com.tarakki.common.entity.Permission;
import com.tarakki.common.entity.Role;
import com.tarakki.organization.enums.OrgMemberRole;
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

/**
 * Converts a validated JWT into a {@link JwtAuthenticationToken} populated with platform-level
 * authorities only. Organization-scoped roles and permissions are evaluated per target {@code orgId}
 * by {@link OrgAccessEvaluator}.
 */
@RequiredArgsConstructor
public class RbacJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final RoleRepository roleRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = List.of();
        if (OrgMemberRole.PLATFORM_ADMIN.name().equalsIgnoreCase(jwt.getClaimAsString("role"))) {
            authorities = loadPlatformAdminAuthorities();
        }
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }

    private Collection<GrantedAuthority> loadPlatformAdminAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + OrgMemberRole.PLATFORM_ADMIN.name()));

        roleRepository.findWithPermissionsByRoleName(OrgMemberRole.PLATFORM_ADMIN.name())
                .map(Role::getPermissions)
                .ifPresent(permissions -> permissions.stream()
                        .map(Permission::getPermissionName)
                        .map(SimpleGrantedAuthority::new)
                        .forEach(authorities::add));

        return authorities;
    }
}
