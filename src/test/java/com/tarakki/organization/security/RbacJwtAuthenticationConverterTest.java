package com.tarakki.organization.security;

import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.entity.Permission;
import com.tarakki.organization.entity.Role;
import com.tarakki.organization.enums.MemberAccountStatus;
import com.tarakki.organization.enums.OrgMemberRole;
import com.tarakki.organization.enums.OrgPermission;
import com.tarakki.organization.repository.OrgMemberRepository;
import com.tarakki.organization.repository.OrganizationRepository;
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
import java.util.List;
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
    private OrganizationRepository organizationRepository;

    @Mock
    private OrgMemberRepository orgMemberRepository;

    @Mock
    private RoleRepository roleRepository;

    private RbacJwtAuthenticationConverter converter;
    private UUID memberId;

    @BeforeEach
    void setUp() {
        converter = new RbacJwtAuthenticationConverter(organizationRepository, orgMemberRepository, roleRepository);
        memberId = UUID.randomUUID();
    }

    @Test
    void convert_shouldAssignOrgOwnerRoleAndSeededPermissionsWhenMemberOwnsOrganization() {
        Role ownerRole = roleWithPermissions(
                OrgMemberRole.ORG_OWNER,
                OrgPermission.Names.CAN_CREATE_ORGANIZATION,
                OrgPermission.Names.CAN_UPDATE_ORGANIZATION
        );

        when(orgMemberRepository.findByMemberIdAndMemberAccountStatus(memberId, MemberAccountStatus.ACCEPTED))
                .thenReturn(List.of());
        when(organizationRepository.existsByOwnerId(memberId)).thenReturn(true);
        when(roleRepository.findWithPermissionsByRoleName(OrgMemberRole.ORG_OWNER.name()))
                .thenReturn(Optional.of(ownerRole));

        AbstractAuthenticationToken token = converter.convert(jwt(memberId.toString(), null));
        Set<String> authorities = authorityNames(token);

        assertTrue(authorities.contains("ROLE_ORG_OWNER"));
        assertTrue(authorities.contains(OrgPermission.Names.CAN_CREATE_ORGANIZATION));
        assertTrue(authorities.contains(OrgPermission.Names.CAN_UPDATE_ORGANIZATION));
    }

    @Test
    void convert_shouldAssignOrgAdminRoleAndSeededPermissionsWhenAcceptedAdminMember() {
        Role adminRole = roleWithPermissions(
                OrgMemberRole.ORG_ADMIN,
                OrgPermission.Names.CAN_INVITE_ORGANIZATION_MEMBER,
                OrgPermission.Names.CAN_LIST_ORGANIZATION_MEMBER
        );

        when(orgMemberRepository.findByMemberIdAndMemberAccountStatus(memberId, MemberAccountStatus.ACCEPTED))
                .thenReturn(List.of(OrgMember.builder().memberId(memberId).role(adminRole).build()));
        when(organizationRepository.existsByOwnerId(memberId)).thenReturn(false);
        when(roleRepository.findWithPermissionsByRoleName(OrgMemberRole.ORG_ADMIN.name()))
                .thenReturn(Optional.of(adminRole));

        AbstractAuthenticationToken token = converter.convert(jwt(memberId.toString(), null));
        Set<String> authorities = authorityNames(token);

        assertTrue(authorities.contains("ROLE_ORG_ADMIN"));
        assertTrue(authorities.contains(OrgPermission.Names.CAN_INVITE_ORGANIZATION_MEMBER));
        assertTrue(authorities.contains(OrgPermission.Names.CAN_LIST_ORGANIZATION_MEMBER));
    }

    @Test
    void convert_shouldAssignOrgMemberRoleAndSeededPermissionsWhenAcceptedMember() {
        Role memberRole = roleWithPermissions(
                OrgMemberRole.ORG_MEMBER,
                OrgPermission.Names.CAN_READ_ORGANIZATION,
                OrgPermission.Names.CAN_READ_ORGANIZATION_MEMBER
        );

        when(orgMemberRepository.findByMemberIdAndMemberAccountStatus(memberId, MemberAccountStatus.ACCEPTED))
                .thenReturn(List.of(OrgMember.builder().memberId(memberId).role(memberRole).build()));
        when(organizationRepository.existsByOwnerId(memberId)).thenReturn(false);
        when(roleRepository.findWithPermissionsByRoleName(OrgMemberRole.ORG_MEMBER.name()))
                .thenReturn(Optional.of(memberRole));

        AbstractAuthenticationToken token = converter.convert(jwt(memberId.toString(), null));
        Set<String> authorities = authorityNames(token);

        assertTrue(authorities.contains("ROLE_ORG_MEMBER"));
        assertTrue(authorities.contains(OrgPermission.Names.CAN_READ_ORGANIZATION));
        assertTrue(authorities.contains(OrgPermission.Names.CAN_READ_ORGANIZATION_MEMBER));
    }

    @Test
    void convert_shouldAssignPlatformAdminRoleWhenRoleClaimIsPlatformAdmin() {
        Role platformAdminRole = roleWithPermissions(
                OrgMemberRole.PLATFORM_ADMIN,
                OrgPermission.Names.CAN_OVERVIEW_ORGANIZATION_ADMIN
        );

        when(orgMemberRepository.findByMemberIdAndMemberAccountStatus(memberId, MemberAccountStatus.ACCEPTED))
                .thenReturn(List.of());
        when(roleRepository.findWithPermissionsByRoleName(OrgMemberRole.PLATFORM_ADMIN.name()))
                .thenReturn(Optional.of(platformAdminRole));

        AbstractAuthenticationToken token = converter.convert(jwt(memberId.toString(), "PLATFORM_ADMIN"));
        Set<String> authorities = authorityNames(token);

        assertTrue(authorities.contains("ROLE_PLATFORM_ADMIN"));
        assertTrue(authorities.contains(OrgPermission.Names.CAN_OVERVIEW_ORGANIZATION_ADMIN));
    }

    @Test
    void convert_shouldReturnEmptyAuthoritiesWhenMemberHasNoRoleOrInvalidSubject() {
        when(orgMemberRepository.findByMemberIdAndMemberAccountStatus(memberId, MemberAccountStatus.ACCEPTED))
                .thenReturn(List.of());
        when(organizationRepository.existsByOwnerId(memberId)).thenReturn(false);

        AbstractAuthenticationToken noRoleToken = converter.convert(jwt(memberId.toString(), null));
        assertTrue(noRoleToken.getAuthorities().isEmpty());

        AbstractAuthenticationToken invalidSubjectToken = converter.convert(jwt("not-a-uuid", null));
        assertEquals("not-a-uuid", invalidSubjectToken.getName());
        assertTrue(invalidSubjectToken.getAuthorities().isEmpty());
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
