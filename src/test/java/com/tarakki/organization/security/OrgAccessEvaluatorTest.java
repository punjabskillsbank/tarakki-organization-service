package com.tarakki.organization.security;

import com.tarakki.common.entity.Permission;
import com.tarakki.common.entity.Role;
import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.enums.MemberAccountStatus;
import com.tarakki.organization.enums.OrgMemberRole;
import com.tarakki.organization.enums.OrgPermission;
import com.tarakki.organization.repository.OrgMemberRepository;
import com.tarakki.organization.repository.OrganizationRepository;
import com.tarakki.organization.repository.RoleRepository;
import com.tarakki.organization.test_utils.factory.OrgMemberTestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrgAccessEvaluatorTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrgMemberRepository orgMemberRepository;

    @Mock
    private RoleRepository roleRepository;

    private OrgAccessEvaluator accessEvaluator;
    private UUID memberId;
    private Long orgA;
    private Long orgB;

    @BeforeEach
    void setUp() {
        accessEvaluator = new OrgAccessEvaluator(organizationRepository, orgMemberRepository, roleRepository);
        memberId = UUID.randomUUID();
        orgA = 100L;
        orgB = 200L;
        setAuthenticatedMember(memberId);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void hasOrgPermission_shouldAllowOrgOwnerOnOwnedOrgAndDenyOtherOrg() {
        Role ownerRole = roleWithPermissions(OrgMemberRole.ORG_OWNER, OrgPermission.Names.CAN_UPDATE_ORGANIZATION);

        when(organizationRepository.existsByOrgIdAndOwnerId(orgA, memberId)).thenReturn(true);
        when(roleRepository.findWithPermissionsByRoleName(OrgMemberRole.ORG_OWNER.name()))
                .thenReturn(Optional.of(ownerRole));

        when(organizationRepository.existsByOrgIdAndOwnerId(orgB, memberId)).thenReturn(false);
        when(orgMemberRepository.findByOrgIdAndMemberIdAndMemberAccountStatus(orgB, memberId, MemberAccountStatus.ACCEPTED))
                .thenReturn(Optional.empty());

        assertTrue(accessEvaluator.hasOrgPermission(orgA, OrgPermission.Names.CAN_UPDATE_ORGANIZATION));
        assertFalse(accessEvaluator.hasOrgPermission(orgB, OrgPermission.Names.CAN_UPDATE_ORGANIZATION));
    }

    @Test
    void hasOrgPermission_shouldUseOrgScopedMembershipRole() {
        Role memberRole = roleWithPermissions(OrgMemberRole.ORG_MEMBER, OrgPermission.Names.CAN_READ_ORGANIZATION);

        when(organizationRepository.existsByOrgIdAndOwnerId(orgA, memberId)).thenReturn(false);
        when(orgMemberRepository.findByOrgIdAndMemberIdAndMemberAccountStatus(orgA, memberId, MemberAccountStatus.ACCEPTED))
                .thenReturn(Optional.of(OrgMember.builder().orgId(orgA).memberId(memberId).role(memberRole).build()));
        when(roleRepository.findWithPermissionsByRoleName(OrgMemberRole.ORG_MEMBER.name()))
                .thenReturn(Optional.of(memberRole));

        assertTrue(accessEvaluator.hasOrgPermission(orgA, OrgPermission.Names.CAN_READ_ORGANIZATION));
        assertFalse(accessEvaluator.hasOrgPermission(orgA, OrgPermission.Names.CAN_UPDATE_ORGANIZATION));
    }

    @Test
    void hasOrgPermission_shouldAllowPlatformAuthorityWithoutOrgMembership() {
        setAuthenticatedMember(memberId, OrgPermission.Names.CAN_READ_ORGANIZATION);

        assertTrue(accessEvaluator.hasOrgPermission(orgB, OrgPermission.Names.CAN_READ_ORGANIZATION));
        verifyNoInteractions(organizationRepository, orgMemberRepository, roleRepository);
    }

    @Test
    void canCreateOrganization_shouldAllowOwnerAndNewUnassociatedMember() {
        Role ownerRole = roleWithPermissions(OrgMemberRole.ORG_OWNER, OrgPermission.Names.CAN_CREATE_ORGANIZATION);

        when(organizationRepository.existsByOwnerId(memberId)).thenReturn(true);
        when(roleRepository.findWithPermissionsByRoleName(OrgMemberRole.ORG_OWNER.name()))
                .thenReturn(Optional.of(ownerRole));

        assertTrue(accessEvaluator.canCreateOrganization());

        when(organizationRepository.existsByOwnerId(memberId)).thenReturn(false);
        when(orgMemberRepository.findByMemberIdAndMemberAccountStatus(memberId, MemberAccountStatus.ACCEPTED))
                .thenReturn(List.of());

        assertTrue(accessEvaluator.canCreateOrganization());
    }

    @Test
    void canCreateOrganization_shouldDenyExistingOrgMemberWithoutCreatePermission() {
        Role memberRole = roleWithPermissions(OrgMemberRole.ORG_MEMBER, OrgPermission.Names.CAN_READ_ORGANIZATION);

        when(organizationRepository.existsByOwnerId(memberId)).thenReturn(false);
        when(orgMemberRepository.findByMemberIdAndMemberAccountStatus(memberId, MemberAccountStatus.ACCEPTED))
                .thenReturn(List.of(OrgMember.builder().orgId(orgA).memberId(memberId).role(memberRole).build()));
        when(roleRepository.findWithPermissionsByRoleName(OrgMemberRole.ORG_MEMBER.name()))
                .thenReturn(Optional.of(memberRole));

        assertFalse(accessEvaluator.canCreateOrganization());
    }

    private void setAuthenticatedMember(UUID id, String... authorities) {
        List<SimpleGrantedAuthority> granted = java.util.Arrays.stream(authorities)
                .map(SimpleGrantedAuthority::new)
                .toList();
        TestingAuthenticationToken auth = new TestingAuthenticationToken(id.toString(), null, granted);
        auth.setAuthenticated(true);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private Role roleWithPermissions(OrgMemberRole roleEnum, String... permissionNames) {
        Role role = OrgMemberTestDataFactory.createRole(roleEnum);
        Set<Permission> permissions = java.util.Arrays.stream(permissionNames)
                .map(name -> Permission.builder().permissionName(name).build())
                .collect(Collectors.toSet());
        role.setPermissions(permissions);
        return role;
    }
}
