package com.tarakki.organization.serviceimpl;

import com.tarakki.common.entity.Organization;
import com.tarakki.common.entity.Role;
import com.tarakki.organization.client.MemberClient;
import com.tarakki.organization.dto.OrganizationDTO;
import com.tarakki.organization.dto.UserOrganizationDTO;
import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.enums.MemberAccountStatus;
import com.tarakki.organization.enums.OrgMemberRole;
import com.tarakki.organization.exceptionhandling.OwnerIdNotFoundException;
import com.tarakki.organization.repository.OrganizationRepository;
import com.tarakki.organization.repository.OrgMemberRepository;
import com.tarakki.organization.repository.RoleRepository;
import com.tarakki.organization.exceptionhandling.OrganizationNotFoundException;
import com.tarakki.organization.test_utils.factory.OrgMemberTestDataFactory;
import com.tarakki.organization.test_utils.factory.OrganizationTestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Captor;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import com.tarakki.organization.exceptionhandling.MemberNotInOrganizationException;
import com.tarakki.common.dto.MemberDTO;
import com.tarakki.organization.dto.OrgMemberDTO;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OrganizationServiceImplTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private MemberClient memberClient;

    @Mock
    private ModelMapper mapper;

    @Mock
    private OrgMemberRepository orgMemberRepository;

    @Mock
    private RoleRepository roleRepository;

    @Captor
    private ArgumentCaptor<OrgMember> orgMemberCaptor;

    private OrganizationServiceImpl organizationService;

    private OrganizationDTO dto;
    private OrganizationDTO updateRequest;
    private Organization organization;
    private UUID ownerId;
    private Long orgId;

    @BeforeEach
    void setup() {
        ownerId = UUID.randomUUID();
        orgId = OrganizationTestDataFactory.createOrganizationId();
        dto = OrganizationTestDataFactory.createOrganizationDTO(orgId, ownerId);
        updateRequest = OrganizationTestDataFactory.createOrganizationUpdateRequest();
        organization = OrganizationTestDataFactory.createOrganizationEntity(orgId, ownerId);
        organizationService = new OrganizationServiceImpl(
                organizationRepository,
                mapper,
                memberClient,
                orgMemberRepository,
                roleRepository
        );
    }

    @Test
    void createOrganization_shouldReturnSavedOrganizationDTO() {
        MemberDTO memberDTO = OrganizationTestDataFactory.createMemberDTO(ownerId, "owner@example.com");

        OrganizationDTO savedDto = dto.toBuilder().orgId(orgId).build();

        OrgMember orgMember = OrganizationTestDataFactory.createOrgMemberEntity(orgId, ownerId);
        Role ownerRole = OrgMemberTestDataFactory.createRole(OrgMemberRole.ORG_OWNER);

        when(memberClient.getMemberById(ownerId)).thenReturn(memberDTO);
        when(mapper.map(any(OrganizationDTO.class), eq(Organization.class)))
                .thenReturn(organization);
        when(organizationRepository.save(any(Organization.class)))
                .thenReturn(organization);
        when(mapper.map(any(Organization.class), eq(OrganizationDTO.class)))
                .thenReturn(savedDto);
        when(roleRepository.findByRoleName(OrgMemberRole.ORG_OWNER.name()))
                .thenReturn(Optional.of(ownerRole));
        when(mapper.map(any(OrgMemberDTO.class), eq(OrgMember.class)))
                .thenReturn(orgMember);

        OrganizationDTO result = organizationService.createOrganization(dto);

        assertNotNull(result);
        assertEquals(savedDto.getOrgId(), result.getOrgId());
        assertEquals(dto.getOrgName(), result.getOrgName());
        assertEquals(dto.getOrgDesc(), result.getOrgDesc());
        assertEquals(dto.getOwnerId(), result.getOwnerId());
        assertEquals(dto.getOrgCity(), result.getOrgCity());
        assertEquals(dto.getOrgAddress(), result.getOrgAddress());
        assertEquals(dto.getOrgPostalCode(), result.getOrgPostalCode());
        assertEquals(dto.getOrgState(), result.getOrgState());
        assertEquals(dto.getOrgCountry(), result.getOrgCountry());

        verify(memberClient).getMemberById(ownerId);
        verify(mapper).map(any(OrganizationDTO.class), eq(Organization.class));
        verify(organizationRepository).save(any(Organization.class));
        verify(mapper).map(any(Organization.class), eq(OrganizationDTO.class));
        verify(mapper).map(any(OrgMemberDTO.class), eq(OrgMember.class));

        verify(orgMemberRepository).save(orgMemberCaptor.capture());
        OrgMember savedOrgMember = orgMemberCaptor.getValue();
        assertEquals(orgMember.getOrgId(), savedOrgMember.getOrgId());
        assertEquals(orgMember.getMemberId(), savedOrgMember.getMemberId());
        assertEquals(orgMember.getMemberAccountStatus(), savedOrgMember.getMemberAccountStatus());
        assertEquals(orgMember.getRole().getRoleName(), savedOrgMember.getRole().getRoleName());
    }

    @Test
    void createOrganization_shouldThrowOwnerIdNotFoundExceptionWhenOwnerIdIsMissing() {
        when(memberClient.getMemberById(ownerId)).thenThrow(new RestClientException("Member not found"));

        OwnerIdNotFoundException exception = assertThrows(OwnerIdNotFoundException.class,
                () -> organizationService.createOrganization(dto));

        assertEquals("owner not found at given ownerId: " + ownerId, exception.getMessage());
        verify(memberClient).getMemberById(ownerId);
    }

    @Test
    void getOrganizationById_shouldReturnOrganizationDTO() {
        when(organizationRepository.findById(orgId)).thenReturn(Optional.of(organization));
        when(organizationRepository.existsMemberInOrganization(orgId, ownerId)).thenReturn(true);
        when(mapper.map(organization, OrganizationDTO.class)).thenReturn(dto);

        OrganizationDTO result = organizationService.getOrganizationById(orgId, ownerId);

        assertNotNull(result);
        assertEquals(dto.getOrgId(), result.getOrgId());
        assertEquals(dto.getOrgName(), result.getOrgName());

        verify(organizationRepository).findById(orgId);
        verify(organizationRepository).existsMemberInOrganization(orgId, ownerId);
        verify(mapper).map(organization, OrganizationDTO.class);
    }

    @Test
    void getOrganizationById_shouldThrowOrganizationNotFoundExceptionWhenOrganizationNotFound() {
        when(organizationRepository.findById(orgId)).thenReturn(Optional.empty());

        OrganizationNotFoundException exception = assertThrows(OrganizationNotFoundException.class,
                () -> organizationService.getOrganizationById(orgId, ownerId));

        assertEquals("Organization with ID " + orgId + " not found", exception.getMessage());
        verify(organizationRepository).findById(orgId);
    }

    @Test
    void getOrganizationById_shouldThrowMemberNotInOrganizationExceptionWhenMemberNotInOrg() {
        when(organizationRepository.findById(orgId)).thenReturn(Optional.of(organization));
        when(organizationRepository.existsMemberInOrganization(orgId, ownerId)).thenReturn(false);

        MemberNotInOrganizationException exception = assertThrows(MemberNotInOrganizationException.class,
                () -> organizationService.getOrganizationById(orgId, ownerId));

        assertEquals("Member " + ownerId + " does not belong to organization " + orgId, exception.getMessage());
        verify(organizationRepository).findById(orgId);
        verify(organizationRepository).existsMemberInOrganization(orgId, ownerId);
    }

    @Test
    void updateOrganization_shouldReturnUpdatedOrganizationDTO() {
        when(organizationRepository.findById(orgId)).thenReturn(Optional.of(organization));
        when(organizationRepository.save(organization)).thenReturn(organization);
        lenient().when(mapper.map(organization, OrganizationDTO.class)).thenReturn(dto);

        OrganizationDTO result = organizationService.updateOrganization(orgId, updateRequest);

        assertNotNull(result);
        assertEquals(dto.getOrgName(), result.getOrgName());
        assertEquals(dto.getOrgCity(), result.getOrgCity());

        verify(organizationRepository).findById(orgId);
        verify(mapper).map(updateRequest, organization);
        verify(organizationRepository).save(organization);
        verify(mapper).map(organization, OrganizationDTO.class);
    }

    @Test
    void updateOrganization_shouldThrowOrganizationNotFoundExceptionWhenOrganizationNotFound() {
        when(organizationRepository.findById(orgId)).thenReturn(Optional.empty());

        OrganizationNotFoundException exception = assertThrows(OrganizationNotFoundException.class,
                () -> organizationService.updateOrganization(orgId, updateRequest));

        assertEquals("Organization with ID " + orgId + " not found", exception.getMessage());
        verify(organizationRepository).findById(orgId);
    }

    @Test
    void existsMemberInOrganization_shouldReturnTrueWhenMemberExists() {
        when(organizationRepository.existsMemberInOrganization(orgId, ownerId)).thenReturn(true);

        boolean result = organizationService.existsMemberInOrganization(orgId, ownerId);

        assertTrue(result);
        verify(organizationRepository).existsMemberInOrganization(orgId, ownerId);
    }

    @Test
    void existsMemberInOrganization_shouldReturnFalseWhenMemberDoesNotExist() {
        when(organizationRepository.existsMemberInOrganization(orgId, ownerId)).thenReturn(false);

        boolean result = organizationService.existsMemberInOrganization(orgId, ownerId);

        assertFalse(result);
        verify(organizationRepository).existsMemberInOrganization(orgId, ownerId);
    }

    @Test
    void getMyOrganizations_shouldReturnActiveAndPendingMembershipsExcludingRejectedAndIncludeOwnedOrgs() {
        Long memberOrgId = 2L;
        Long pendingOrgId = 3L;
        Long rejectedOrgId = 4L;
        Long ownedOnlyOrgId = 5L;

        Organization memberOrg = OrganizationTestDataFactory.createOrganizationEntity(memberOrgId, UUID.randomUUID());
        memberOrg.setOrgName("Member Org");
        Organization pendingOrg = OrganizationTestDataFactory.createOrganizationEntity(pendingOrgId, UUID.randomUUID());
        pendingOrg.setOrgName("Pending Org");
        Organization ownedOnlyOrg = OrganizationTestDataFactory.createOrganizationEntity(ownedOnlyOrgId, ownerId);
        ownedOnlyOrg.setOrgName("Owned Only Org");

        OrgMember acceptedMember = OrgMember.builder()
                .orgMemberId(10L)
                .orgId(memberOrgId)
                .memberId(ownerId)
                .memberAccountStatus(MemberAccountStatus.ACCEPTED)
                .role(OrgMemberTestDataFactory.createRole(OrgMemberRole.ORG_ADMIN))
                .build();
        OrgMember pendingMember = OrgMember.builder()
                .orgMemberId(11L)
                .orgId(pendingOrgId)
                .memberId(ownerId)
                .memberAccountStatus(MemberAccountStatus.PENDING)
                .role(OrgMemberTestDataFactory.createRole(OrgMemberRole.ORG_MEMBER))
                .build();
        OrgMember rejectedMember = OrgMember.builder()
                .orgMemberId(12L)
                .orgId(rejectedOrgId)
                .memberId(ownerId)
                .memberAccountStatus(MemberAccountStatus.REJECTED)
                .role(OrgMemberTestDataFactory.createRole(OrgMemberRole.ORG_MEMBER))
                .build();

        when(orgMemberRepository.findByMemberId(ownerId))
                .thenReturn(List.of(acceptedMember, pendingMember, rejectedMember));
        when(organizationRepository.findByOwnerId(ownerId))
                .thenReturn(List.of(ownedOnlyOrg));
        when(organizationRepository.findAllById(Set.of(memberOrgId, pendingOrgId)))
                .thenReturn(List.of(memberOrg, pendingOrg));

        List<UserOrganizationDTO> result = organizationService.getMyOrganizations(ownerId);

        assertEquals(3, result.size());
        assertEquals(memberOrgId, result.get(0).getOrgId());
        assertEquals("Member Org", result.get(0).getOrgName());
        assertEquals(OrgMemberRole.ORG_ADMIN, result.get(0).getOrgMemberRole());
        assertEquals(MemberAccountStatus.ACCEPTED, result.get(0).getMemberAccountStatus());

        assertEquals(pendingOrgId, result.get(1).getOrgId());
        assertEquals(MemberAccountStatus.PENDING, result.get(1).getMemberAccountStatus());

        assertEquals(ownedOnlyOrgId, result.get(2).getOrgId());
        assertEquals("Owned Only Org", result.get(2).getOrgName());
        assertEquals(OrgMemberRole.ORG_OWNER, result.get(2).getOrgMemberRole());
        assertEquals(MemberAccountStatus.ACCEPTED, result.get(2).getMemberAccountStatus());
    }

    @Test
    void getMyOrganizations_shouldReturnEmptyListWhenNoMembershipsOrOwnedOrgs() {
        when(orgMemberRepository.findByMemberId(ownerId)).thenReturn(List.of());
        when(organizationRepository.findByOwnerId(ownerId)).thenReturn(List.of());

        List<UserOrganizationDTO> result = organizationService.getMyOrganizations(ownerId);

        assertTrue(result.isEmpty());
    }
}
