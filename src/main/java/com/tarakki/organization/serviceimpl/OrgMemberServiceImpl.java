package com.tarakki.organization.serviceimpl;

import com.tarakki.common.dto.MemberDTO;
import com.tarakki.common.config.MapperConfig;
import com.tarakki.organization.client.MemberClient;
import com.tarakki.organization.dto.OrgMemberDTO;
import com.tarakki.organization.dto.OrgMemberUpdateRequest;
import com.tarakki.common.entity.Role;
import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.enums.OrgMemberRole;
import com.tarakki.organization.exceptionhandling.OrgMemberNotFoundException;
import com.tarakki.organization.exceptionhandling.OrganizationNotFoundException;
import com.tarakki.organization.exceptionhandling.RoleNotFoundException;
import com.tarakki.organization.repository.OrgMemberRepository;
import com.tarakki.organization.repository.OrganizationRepository;
import com.tarakki.organization.repository.RoleRepository;
import com.tarakki.organization.service.OrgMemberService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrgMemberServiceImpl implements OrgMemberService {

    private final ModelMapper modelMapper;
    private final OrgMemberRepository orgMemberRepository;
    private final OrganizationRepository organizationRepository;
    private final MemberClient memberClient;
    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public OrgMemberDTO addMemberToOrg(OrgMemberDTO orgMemberDto, Long orgId) {

        organizationRepository.findById(orgId)
                .orElseThrow(() -> new OrganizationNotFoundException(orgId));

        MemberDTO member = memberClient.findMemberByEmail(orgMemberDto.getEmail());

        if (member == null) {
            MemberDTO newMember = new MemberDTO();
            newMember.setEmail(orgMemberDto.getEmail());
            member = memberClient.createMember(newMember);
        }

        orgMemberDto.setMemberId(member.getMemberId());

        OrgMember orgMember = modelMapper.map(orgMemberDto, OrgMember.class);
        orgMember.setRole(resolveRole(orgMemberDto.getOrgMemberRole()));

        OrgMember savedOrgMember = orgMemberRepository.save(orgMember);

        return toOrgMemberDTO(savedOrgMember);
    }

    @Override
    public List<OrgMemberDTO> getMembersByOrgId(Long orgId) {
        organizationRepository.findById(orgId)
                .orElseThrow(() -> new OrganizationNotFoundException(orgId));

        List<OrgMember> orgMembers = orgMemberRepository.findByOrgId(orgId);

        return orgMembers.stream()
                .map(this::toOrgMemberDTO)
                .toList();
    }

    @Override
    public OrgMemberDTO getOrgMemberById(Long orgMemberId, Long orgId) {
        organizationRepository.findById(orgId)
                .orElseThrow(() -> new OrganizationNotFoundException(orgId));

        OrgMember orgMember = orgMemberRepository.findByOrgMemberIdAndOrgId(orgMemberId, orgId)
                .orElseThrow(() -> new OrgMemberNotFoundException(orgMemberId, orgId));

        MemberDTO member = memberClient.getMemberById(orgMember.getMemberId());

        return toOrgMemberDTO(orgMember).toBuilder()
                .email(member.getEmail())
                .build();
    }

    @Override
    @Transactional
    public OrgMemberDTO updateOrgMember(Long orgMemberId, Long orgId, OrgMemberUpdateRequest updateRequest) {
        organizationRepository.findById(orgId)
                .orElseThrow(() -> new OrganizationNotFoundException(orgId));

        OrgMember orgMember = orgMemberRepository.findByOrgMemberIdAndOrgId(orgMemberId, orgId)
                .orElseThrow(() -> new OrgMemberNotFoundException(orgMemberId, orgId));

        if (updateRequest.getMemberAccountStatus() != null) {
            orgMember.setMemberAccountStatus(updateRequest.getMemberAccountStatus());
        }

        if (updateRequest.getOrgMemberRole() != null) {
            orgMember.setRole(resolveRole(updateRequest.getOrgMemberRole()));
        }

        OrgMember updatedOrgMember = orgMemberRepository.save(orgMember);

        return toOrgMemberDTO(updatedOrgMember);
    }

    private Role resolveRole(OrgMemberRole role) {
        return roleRepository.findByRoleName(role.name())
                .orElseThrow(() -> new RoleNotFoundException(role.name()));
    }

    private OrgMemberDTO toOrgMemberDTO(OrgMember orgMember) {
        OrgMemberDTO dto = modelMapper.map(orgMember, OrgMemberDTO.class);
        if (orgMember.getRole() != null) {
            dto.setOrgMemberRole(OrgMemberRole.valueOf(orgMember.getRole().getRoleName()));
        }
        return dto;
    }

    @Override
    @Transactional
    public void deleteOrgMember(Long orgMemberId, Long OrgId) {
        orgMemberRepository.deleteOrgMemberByOrgMemberId(orgMemberId, OrgId);
    }
}
