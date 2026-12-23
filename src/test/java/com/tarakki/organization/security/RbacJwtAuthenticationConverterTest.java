package com.tarakki.organization.security;

import com.tarakki.common.entity.Permission;
import com.tarakki.common.entity.Role;
import com.tarakki.organization.enums.OrgMemberRole;
import com.tarakki.organization.enums.OrgPermission;
import com.tarakki.organization.repository.RoleRepository;
import com.tarakki.organization.test_utils.factory.OrgMemberTestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RbacJwtAuthenticationConverterTest {

    @Mock
    private RoleRepository roleRepository;

    private RbacJwtAuthenticationConverter converter;
    private UUID memberId;

    @BeforeEach
    void setUp() {
        converter = new RbacJwtAuthenticationConverter(roleRepository);
        memberId = UUID.randomUUID();
    }

    @Test
    void convert_shouldAssignPlatformAdminRoleAndPermissionsWhenRoleClaimIsPlatformAdmin() {
        Role platformAdminRole = roleWithPermissions(
                OrgMemberRole.PLATFORM_ADMIN,
                OrgPermission.Names.CAN_OVERVIEW_ORGANIZATION_ADMIN,
                OrgPermission.Names.CAN_READ_ORGANIZATION
        );

        when(roleRepository.findWithPermissionsByRoleName(OrgMemberRole.PLATFORM_ADMIN.name()))
                .thenReturn(Optional.of(platformAdminRole));

        AbstractAuthenticationToken token = converter.convert(jwt(memberId.toString(), "PLATFORM_ADMIN"));
        Set<String> authorities = authorityNames(token);

        assertEquals(memberId.toString(), token.getName());
        assertTrue(authorities.contains("ROLE_PLATFORM_ADMIN"));
        assertTrue(authorities.contains(OrgPermission.Names.CAN_OVERVIEW_ORGANIZATION_ADMIN));
        assertTrue(authorities.contains(OrgPermission.Names.CAN_READ_ORGANIZATION));
    }

    @Test
    void convert_shouldNotFlattenOrgRolesIntoJwtAuthoritiesWhenNotPlatformAdmin() {
        AbstractAuthenticationToken tokenWithoutClaim = converter.convert(jwt(memberId.toString(), null));
        assertEquals(memberId.toString(), tokenWithoutClaim.getName());
        assertTrue(tokenWithoutClaim.getAuthorities().isEmpty());

        AbstractAuthenticationToken tokenWithOrgClaim = converter.convert(jwt(memberId.toString(), "ORG_OWNER"));
        assertTrue(tokenWithOrgClaim.getAuthorities().isEmpty());

        verifyNoInteractions(roleRepository);
    }

    private Role roleWithPermissions(OrgMemberRole roleEnum, String... permissionNames) {
        Role role = OrgMemberTestDataFactory.createRole(roleEnum);
        Set<Permission> permissions = java.util.Arrays.stream(permissionNames)
                .map(name -> Permission.builder().permissionName(name).build())
                .collect(Collectors.toSet());
        role.setPermissions(permissions);
        return role;
    }

    private Set<String> authorityNames(AbstractAuthenticationToken token) {
        return token.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    private Jwt jwt(String subject, String roleClaim) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject(subject)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600));
        if (roleClaim != null) {
            builder.claim("role", roleClaim);
        }
        return builder.build();
    }
}
