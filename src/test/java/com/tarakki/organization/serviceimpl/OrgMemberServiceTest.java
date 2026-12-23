package com.tarakki.organization.serviceimpl;

import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.entity.Organization;
import com.tarakki.common.entity.Role;
import com.tarakki.organization.client.MemberClient;
import com.tarakki.organization.dto.OrgMemberDTO;
import com.tarakki.organization.dto.OrgMemberUpdateRequest;
import com.tarakki.organization.enums.MemberAccountStatus;
import com.tarakki.organization.exceptionhandling.OrgMemberNotFoundException;
import com.tarakki.organization.exceptionhandling.OrganizationNotFoundException;
import com.tarakki.organization.exceptionhandling.RoleNotFoundException;
import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.repository.OrgMemberRepository;
import com.tarakki.organization.repository.OrganizationRepository;
import com.tarakki.organization.repository.RoleRepository;
import com.tarakki.organization.test_utils.factory.OrgMemberTestDataFactory;
import com.tarakki.organization.test_utils.factory.OrganizationTestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
public class OrgMemberServiceTest {

    @Mock
    private ModelMapper mapper;

    @Mock
    private OrgMemberRepository orgMemberRepository;

    @InjectMocks
    private OrgMemberServiceImpl orgMemberService;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private MemberClient memberClient;

    @Mock
    private RoleRepository roleRepository;

    private OrgMember orgMember;
    private OrgMemberDTO orgMemberDto;
    private MemberDTO member;
    private Organization organization;
    private List<OrgMember> orgMembers;
    private List<OrgMemberDTO> orgMemberDtos;

    @BeforeEach
    void setup() {
        orgMember = OrgMemberTestDataFactory.createOrgMember();

        orgMemberDto = OrgMemberTestDataFactory.createOrgMemberDTO();

        UUID memberId = orgMemberDto.getMemberId();

        member = OrganizationTestDataFactory.createMemberDTO(memberId, orgMemberDto.getEmail());

        organization = OrganizationTestDataFactory.createOrganizationEntity(orgMemberDto.getOrgId(), memberId);

        orgMembers = OrgMemberTestDataFactory.createOrgMemberList();

        orgMemberDtos = OrgMemberTestDataFactory.createOrgMemberDTOList();
    }

    @Test
    void createOrgMember() {
        when(organizationRepository.findById(orgMemberDto.getOrgId()))
                .thenReturn(Optional.of(organization));

        when(memberClient.findMemberByEmail(orgMemberDto.getEmail()))
                .thenReturn(member);

        when(mapper.map(any(OrgMemberDTO.class), eq(OrgMember.class)))
                .thenReturn(orgMember);

        when(roleRepository.findByRoleName(orgMemberDto.getOrgMemberRole().name()))
                .thenReturn(Optional.of(OrgMemberTestDataFactory.createRole(orgMemberDto.getOrgMemberRole())));

        when(orgMemberRepository.save(any(OrgMember.class)))
                .thenReturn(orgMember);

        when(mapper.map(any(OrgMember.class), eq(OrgMemberDTO.class)))
                .thenReturn(orgMemberDto);

        OrgMemberDTO result = orgMemberService.addMemberToOrg(orgMemberDto, orgMemberDto.getOrgId());

        assertNotNull(result);
        assertEquals(orgMemberDto.getOrgId(), result.getOrgId());
        assertEquals(member.getMemberId(), result.getMemberId());
        assertEquals(orgMemberDto.getMemberAccountStatus(), result.getMemberAccountStatus());
        assertEquals(orgMemberDto.getOrgMemberRole(), result.getOrgMemberRole());

        ArgumentCaptor<OrgMemberDTO> orgMemberDtoCaptor = ArgumentCaptor.forClass(OrgMemberDTO.class);

        verify(organizationRepository).findById(orgMemberDto.getOrgId());
        verify(memberClient).findMemberByEmail(orgMemberDto.getEmail());
        verify(memberClient, never()).createMember(any(MemberDTO.class));
        verify(mapper).map(orgMemberDtoCaptor.capture(), eq(OrgMember.class));
        verify(orgMemberRepository).save(any(OrgMember.class));
        verify(mapper).map(any(OrgMember.class), eq(OrgMemberDTO.class));

        assertEquals(member.getMemberId(), orgMemberDtoCaptor.getValue().getMemberId());
    }

    @Test
    void createOrgMember_shouldCreateMemberWhenEmailHasNoMember() {
        UUID createdMemberId = UUID.randomUUID();
        MemberDTO createdMember = OrganizationTestDataFactory.createMemberDTO(createdMemberId,
                orgMemberDto.getEmail());

        when(organizationRepository.findById(orgMemberDto.getOrgId()))
                .thenReturn(Optional.of(organization));

        when(memberClient.findMemberByEmail(orgMemberDto.getEmail()))
                .thenReturn(null);

        when(memberClient.createMember(any(MemberDTO.class)))
                .thenReturn(createdMember);

        when(mapper.map(any(OrgMemberDTO.class), eq(OrgMember.class)))
                .thenReturn(orgMember);

        when(roleRepository.findByRoleName(orgMemberDto.getOrgMemberRole().name()))
                .thenReturn(Optional.of(OrgMemberTestDataFactory.createRole(orgMemberDto.getOrgMemberRole())));

        when(orgMemberRepository.save(any(OrgMember.class)))
                .thenReturn(orgMember);

        when(mapper.map(any(OrgMember.class), eq(OrgMemberDTO.class)))
                .thenReturn(orgMemberDto);

        OrgMemberDTO result = orgMemberService.addMemberToOrg(orgMemberDto, orgMemberDto.getOrgId());

        assertNotNull(result);

        ArgumentCaptor<MemberDTO> memberCaptor = ArgumentCaptor.forClass(MemberDTO.class);
        ArgumentCaptor<OrgMemberDTO> orgMemberDtoCaptor = ArgumentCaptor.forClass(OrgMemberDTO.class);

        verify(organizationRepository).findById(orgMemberDto.getOrgId());
        verify(memberClient).findMemberByEmail(orgMemberDto.getEmail());
        verify(memberClient).createMember(memberCaptor.capture());
        verify(mapper).map(orgMemberDtoCaptor.capture(), eq(OrgMember.class));
        verify(orgMemberRepository).save(any(OrgMember.class));
        verify(mapper).map(any(OrgMember.class), eq(OrgMemberDTO.class));

        assertEquals(orgMemberDto.getEmail(), memberCaptor.getValue().getEmail());
        assertEquals(createdMemberId, orgMemberDtoCaptor.getValue().getMemberId());
    }

    @Test
    void createOrgMember_shouldThrowOrgNotFoundExceptionWhenOrgIdIsMissing() {
        when(organizationRepository.findById(orgMember.getOrgId()))
                .thenReturn(Optional.empty());

        OrganizationNotFoundException exception = assertThrows(OrganizationNotFoundException.class,
                () -> orgMemberService.addMemberToOrg(orgMemberDto, orgMember.getOrgId()));

        assertEquals("Organization with ID " + orgMember.getOrgId() + " not found", exception.getMessage());

        verify(organizationRepository).findById(orgMember.getOrgId());
        verify(memberClient, never()).findMemberByEmail(any());
        verify(memberClient, never()).createMember(any(MemberDTO.class));
        verify(orgMemberRepository, never()).save(any(OrgMember.class));
    }

    @Test
    void getMembersByOrgId_shouldReturnOrgMemberDTOList() {
        Long orgId = organization.getOrgId();

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.of(organization));

        when(orgMemberRepository.findByOrgId(orgId))
                .thenReturn(orgMembers);

        when(mapper.map(orgMembers.get(0), OrgMemberDTO.class))
                .thenReturn(orgMemberDtos.get(0));

        when(mapper.map(orgMembers.get(1), OrgMemberDTO.class))
                .thenReturn(orgMemberDtos.get(1));

        List<OrgMemberDTO> result = orgMemberService.getMembersByOrgId(orgId);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(orgMemberDtos.get(0).getOrgMemberId(), result.get(0).getOrgMemberId());
        assertEquals(orgMemberDtos.get(0).getOrgId(), result.get(0).getOrgId());
        assertEquals(orgMemberDtos.get(0).getMemberId(), result.get(0).getMemberId());
        assertEquals(orgMemberDtos.get(0).getMemberAccountStatus(), result.get(0).getMemberAccountStatus());
        assertEquals(orgMemberDtos.get(0).getOrgMemberRole(), result.get(0).getOrgMemberRole());
        assertEquals(orgMemberDtos.get(1).getMemberId(), result.get(1).getMemberId());
        assertEquals(orgMemberDtos.get(1).getOrgMemberRole(), result.get(1).getOrgMemberRole());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository).findByOrgId(orgId);
        verify(mapper).map(orgMembers.get(0), OrgMemberDTO.class);
        verify(mapper).map(orgMembers.get(1), OrgMemberDTO.class);
    }

    @Test
    void getMembersByOrgId_shouldThrowOrganizationNotFoundExceptionWhenOrgIdIsNotFound() {
        Long orgId = organization.getOrgId();

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.empty());

        OrganizationNotFoundException exception = assertThrows(OrganizationNotFoundException.class,
                () -> orgMemberService.getMembersByOrgId(orgId));

        assertEquals("Organization with ID " + orgId + " not found", exception.getMessage());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository, never()).findByOrgId(orgId);
        verify(mapper, never()).map(any(), any());
    }

    @Test
    void getMembersByOrgId_shouldReturnEmptyListWhenOrgHasNoMembers() {
        Long orgId = organization.getOrgId();

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.of(organization));

        when(orgMemberRepository.findByOrgId(orgId))
                .thenReturn(List.of());

        List<OrgMemberDTO> result = orgMemberService.getMembersByOrgId(orgId);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository).findByOrgId(orgId);
        verify(mapper, never()).map(any(), any());
    }

    @Test
    void getOrgMemberById_shouldReturnOrgMemberDTOWithEmail() {
        Long orgId = organization.getOrgId();
        Long orgMemberId = orgMember.getOrgMemberId();
        MemberDTO profile = OrganizationTestDataFactory.createMemberDTO(orgMember.getMemberId(),
                "profile.email@example.com");

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.of(organization));

        when(orgMemberRepository.findByOrgMemberIdAndOrgId(orgMemberId, orgId))
                .thenReturn(Optional.of(orgMember));

        when(memberClient.getMemberById(orgMember.getMemberId()))
                .thenReturn(profile);

        when(mapper.map(orgMember, OrgMemberDTO.class))
                .thenReturn(orgMemberDto);

        OrgMemberDTO result = orgMemberService.getOrgMemberById(orgMemberId, orgId);

        assertNotNull(result);
        assertEquals("profile.email@example.com", result.getEmail());
        assertEquals(orgMemberDto.getOrgId(), result.getOrgId());
        assertEquals(orgMemberDto.getMemberId(), result.getMemberId());
        assertEquals(orgMemberDto.getMemberAccountStatus(), result.getMemberAccountStatus());
        assertEquals(orgMemberDto.getOrgMemberRole(), result.getOrgMemberRole());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository).findByOrgMemberIdAndOrgId(orgMemberId, orgId);
        verify(memberClient).getMemberById(orgMember.getMemberId());
        verify(mapper).map(orgMember, OrgMemberDTO.class);
    }

    @Test
    void getOrgMemberById_shouldThrowOrganizationNotFoundExceptionWhenOrgIdIsNotFound() {
        Long orgId = organization.getOrgId();
        Long orgMemberId = orgMember.getOrgMemberId();

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.empty());

        OrganizationNotFoundException exception = assertThrows(OrganizationNotFoundException.class,
                () -> orgMemberService.getOrgMemberById(orgMemberId, orgId));

        assertEquals("Organization with ID " + orgId + " not found", exception.getMessage());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository, never()).findByOrgMemberIdAndOrgId(anyLong(), anyLong());
        verify(memberClient, never()).getMemberById(any());
        verify(mapper, never()).map(any(), any());
    }

    @Test
    void getOrgMemberById_shouldThrowOrgMemberNotFoundExceptionWhenOrgMemberIsNotFound() {
        Long orgId = organization.getOrgId();
        Long orgMemberId = orgMember.getOrgMemberId();

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.of(organization));

        when(orgMemberRepository.findByOrgMemberIdAndOrgId(orgMemberId, orgId))
                .thenReturn(Optional.empty());

        OrgMemberNotFoundException exception = assertThrows(OrgMemberNotFoundException.class,
                () -> orgMemberService.getOrgMemberById(orgMemberId, orgId));

        assertEquals("Org member with ID " + orgMemberId + " not found in organization " + orgId,
                exception.getMessage());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository).findByOrgMemberIdAndOrgId(orgMemberId, orgId);
        verify(memberClient, never()).getMemberById(any());
        verify(mapper, never()).map(any(), any());
    }

    @Test
    void updateOrgMember_shouldUpdateStatusAndRole() {
        Long orgId = organization.getOrgId();
        Long orgMemberId = orgMember.getOrgMemberId();
        OrgMemberUpdateRequest updateRequest = OrgMemberTestDataFactory.createOrgMemberUpdateRequest();

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.of(organization));

        when(orgMemberRepository.findByOrgMemberIdAndOrgId(orgMemberId, orgId))
                .thenReturn(Optional.of(orgMember));

        when(roleRepository.findByRoleName(updateRequest.getOrgMemberRole().name()))
                .thenReturn(Optional.of(OrgMemberTestDataFactory.createRole(updateRequest.getOrgMemberRole())));

        when(orgMemberRepository.save(orgMember))
                .thenReturn(orgMember);

        when(mapper.map(orgMember, OrgMemberDTO.class))
                .thenReturn(orgMemberDto);

        OrgMemberDTO result = orgMemberService.updateOrgMember(orgMemberId, orgId, updateRequest);

        assertNotNull(result);
        assertEquals(orgMemberDto, result);
        assertEquals(updateRequest.getMemberAccountStatus(), orgMember.getMemberAccountStatus());
        assertEquals(updateRequest.getOrgMemberRole().name(), orgMember.getRole().getRoleName());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository).findByOrgMemberIdAndOrgId(orgMemberId, orgId);
        verify(orgMemberRepository).save(orgMember);
        verify(mapper).map(orgMember, OrgMemberDTO.class);
        verify(memberClient, never()).findMemberByEmail(any());
    }

    @Test
    void updateOrgMember_shouldKeepExistingValuesWhenRequestFieldsAreNull() {
        Long orgId = organization.getOrgId();
        Long orgMemberId = orgMember.getOrgMemberId();
        OrgMemberUpdateRequest updateRequest = new OrgMemberUpdateRequest();
        MemberAccountStatus originalStatus = orgMember.getMemberAccountStatus();
        Role originalRole = orgMember.getRole();

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.of(organization));

        when(orgMemberRepository.findByOrgMemberIdAndOrgId(orgMemberId, orgId))
                .thenReturn(Optional.of(orgMember));

        when(orgMemberRepository.save(orgMember))
                .thenReturn(orgMember);

        when(mapper.map(orgMember, OrgMemberDTO.class))
                .thenReturn(orgMemberDto);

        OrgMemberDTO result = orgMemberService.updateOrgMember(orgMemberId, orgId, updateRequest);

        assertNotNull(result);
        assertEquals(originalStatus, orgMember.getMemberAccountStatus());
        assertEquals(originalRole, orgMember.getRole());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository).findByOrgMemberIdAndOrgId(orgMemberId, orgId);
        verify(orgMemberRepository).save(orgMember);
        verify(mapper).map(orgMember, OrgMemberDTO.class);
    }

    @Test
    void updateOrgMember_shouldThrowOrganizationNotFoundExceptionWhenOrgIdIsNotFound() {
        Long orgId = organization.getOrgId();
        Long orgMemberId = orgMember.getOrgMemberId();
        OrgMemberUpdateRequest updateRequest = OrgMemberTestDataFactory.createOrgMemberUpdateRequest();

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.empty());

        OrganizationNotFoundException exception = assertThrows(OrganizationNotFoundException.class,
                () -> orgMemberService.updateOrgMember(orgMemberId, orgId, updateRequest));

        assertEquals("Organization with ID " + orgId + " not found", exception.getMessage());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository, never()).findByOrgMemberIdAndOrgId(anyLong(), anyLong());
        verify(orgMemberRepository, never()).save(any(OrgMember.class));
        verify(mapper, never()).map(any(), any());
    }

    @Test
    void updateOrgMember_shouldThrowOrgMemberNotFoundExceptionWhenOrgMemberIsNotFound() {
        Long orgId = organization.getOrgId();
        Long orgMemberId = orgMember.getOrgMemberId();
        OrgMemberUpdateRequest updateRequest = OrgMemberTestDataFactory.createOrgMemberUpdateRequest();

        when(organizationRepository.findById(orgId))
                .thenReturn(Optional.of(organization));

        when(orgMemberRepository.findByOrgMemberIdAndOrgId(orgMemberId, orgId))
                .thenReturn(Optional.empty());

        OrgMemberNotFoundException exception = assertThrows(OrgMemberNotFoundException.class,
                () -> orgMemberService.updateOrgMember(orgMemberId, orgId, updateRequest));

        assertEquals("Org member with ID " + orgMemberId + " not found in organization " + orgId,
                exception.getMessage());

        verify(organizationRepository).findById(orgId);
        verify(orgMemberRepository).findByOrgMemberIdAndOrgId(orgMemberId, orgId);
        verify(orgMemberRepository, never()).save(any(OrgMember.class));
        verify(mapper, never()).map(any(), any());
    }

    @Test
    void updateOrgMember_shouldThrowRoleNotFoundExceptionWhenRoleDoesNotExist() {
        Long orgId = organization.getOrgId();
        Long orgMemberId = orgMember.getOrgMemberId();
        OrgMemberUpdateRequest updateRequest = OrgMemberTestDataFactory.createOrgMemberUpdateRequest();

        when(organizationRepository.findById(orgId)).thenReturn(Optional.of(organization));
        when(orgMemberRepository.findByOrgMemberIdAndOrgId(orgMemberId, orgId)).thenReturn(Optional.of(orgMember));
        when(roleRepository.findByRoleName(updateRequest.getOrgMemberRole().name())).thenReturn(Optional.empty());

        RoleNotFoundException exception = assertThrows(RoleNotFoundException.class,
                () -> orgMemberService.updateOrgMember(orgMemberId, orgId, updateRequest));

        assertEquals("Role not found: " + updateRequest.getOrgMemberRole().name(), exception.getMessage());
        verify(orgMemberRepository, never()).save(any(OrgMember.class));
    }

    @Test
    void shouldDeleteBoard() {
        Long orgId = organization.getOrgId();

        orgMemberService.deleteOrgMember(1L, orgId);

        verify(orgMemberRepository).deleteOrgMemberByOrgMemberId(1L, orgId);
        verify(orgMemberRepository, never()).existsById(anyLong());
    }
}
