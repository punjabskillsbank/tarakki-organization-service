package com.tarakki.organization.serviceimpl;

import com.tarakki.organization.dto.OrgMemberDTO;
import com.tarakki.organization.dto.UserOrganizationDTO;
import com.tarakki.organization.enums.MemberAccountStatus;
import com.tarakki.organization.enums.OrgMemberRole;
import com.tarakki.common.entity.Organization;
import com.tarakki.common.entity.Role;
import com.tarakki.organization.client.MemberClient;
import com.tarakki.organization.dto.OrganizationDTO;
import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.exceptionhandling.MemberNotInOrganizationException;
import com.tarakki.organization.exceptionhandling.OrganizationNotFoundException;
import com.tarakki.organization.exceptionhandling.OwnerIdNotFoundException;
import com.tarakki.organization.exceptionhandling.RoleNotFoundException;
import com.tarakki.organization.repository.OrganizationRepository;
import com.tarakki.organization.repository.OrgMemberRepository;
import com.tarakki.organization.repository.RoleRepository;
import com.tarakki.organization.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrganizationServiceImpl implements OrganizationService {
    private final OrganizationRepository organizationRepository;
    private final ModelMapper mapper;
    private final MemberClient memberClient;
    private final OrgMemberRepository orgMemberRepository;
    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public OrganizationDTO createOrganization(OrganizationDTO organizationRequest) {
        UUID ownerId = organizationRequest.getOwnerId();
        try {
            memberClient.getMemberById(ownerId);
        } catch (RestClientException e) {
            throw new OwnerIdNotFoundException(ownerId);
        }
        OrganizationDTO savedOrganizationDto = saveOrganization(organizationRequest);

        saveOrgMember(savedOrganizationDto.getOrgId(), ownerId);

        return savedOrganizationDto;
    }

    private void saveOrgMember(Long orgId, UUID memberId) {
        Role ownerRole = roleRepository.findByRoleName(OrgMemberRole.ORG_OWNER.name())
                .orElseThrow(() -> new RoleNotFoundException(OrgMemberRole.ORG_OWNER.name()));
        OrgMemberDTO orgMemberDTO = OrgMemberDTO.builder()
                .orgId(orgId)
                .memberId(memberId)
                .memberAccountStatus(MemberAccountStatus.ACCEPTED)
                .orgMemberRole(OrgMemberRole.ORG_OWNER)
                .build();
        OrgMember orgMember = mapper.map(orgMemberDTO, OrgMember.class);
        orgMember.setRole(ownerRole);
        orgMemberRepository.save(orgMember);
    }

    private OrganizationDTO saveOrganization(OrganizationDTO organizationRequest) {
        Organization organization = mapper.map(organizationRequest, Organization.class);
        Organization savedOrganization = organizationRepository.save(organization);
        return mapper.map(savedOrganization, OrganizationDTO.class);
    }

    @Override
    public OrganizationDTO getOrganizationById(Long organizationId, UUID memberId) {
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new OrganizationNotFoundException(organizationId));
        if (!organizationRepository.existsMemberInOrganization(organizationId, memberId)) {
            throw new MemberNotInOrganizationException(memberId, organizationId);
        }
        return mapper.map(organization, OrganizationDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserOrganizationDTO> getMyOrganizations(UUID memberId) {
        List<OrgMember> memberships = orgMemberRepository.findByMemberId(memberId);
        List<Organization> ownedOrganizations = organizationRepository.findByOwnerId(memberId);

        Map<Long, Organization> organizationsById = new HashMap<>();
        for (Organization owned : ownedOrganizations) {
            organizationsById.put(owned.getOrgId(), owned);
        }

        Set<Long> missingOrgIds = new HashSet<>();
        for (OrgMember membership : memberships) {
            if (membership.getMemberAccountStatus() != MemberAccountStatus.REJECTED
                    && !organizationsById.containsKey(membership.getOrgId())) {
                missingOrgIds.add(membership.getOrgId());
            }
        }

        if (!missingOrgIds.isEmpty()) {
            organizationRepository.findAllById(missingOrgIds)
                    .forEach(org -> organizationsById.put(org.getOrgId(), org));
        }

        List<UserOrganizationDTO> result = new ArrayList<>();
        Set<Long> includedOrgIds = new HashSet<>();

        for (OrgMember membership : memberships) {
            if (membership.getMemberAccountStatus() == MemberAccountStatus.REJECTED) {
                continue;
            }
            Organization org = organizationsById.get(membership.getOrgId());
            boolean isOwner = org != null && memberId.equals(org.getOwnerId());
            OrgMemberRole role = isOwner
                    ? OrgMemberRole.ORG_OWNER
                    : membership.getRole() != null
                        ? OrgMemberRole.valueOf(membership.getRole().getRoleName())
                        : null;

            result.add(UserOrganizationDTO.builder()
                    .orgId(membership.getOrgId())
                    .orgName(org != null ? org.getOrgName() : "")
                    .orgMemberId(membership.getOrgMemberId())
                    .orgMemberRole(role)
                    .memberAccountStatus(membership.getMemberAccountStatus())
                    .createdAt(membership.getCreatedAt())
                    .build());
            includedOrgIds.add(membership.getOrgId());
        }

        for (Organization owned : ownedOrganizations) {
            if (!includedOrgIds.contains(owned.getOrgId())) {
                result.add(UserOrganizationDTO.builder()
                        .orgId(owned.getOrgId())
                        .orgName(owned.getOrgName())
                        .orgMemberRole(OrgMemberRole.ORG_OWNER)
                        .memberAccountStatus(MemberAccountStatus.ACCEPTED)
                        .build());
            }
        }

        return result;
    }

    @Override
    public boolean existsMemberInOrganization(Long organizationId, UUID memberId) {
        return organizationRepository.existsMemberInOrganization(organizationId, memberId);
    }

    @Override
    @Transactional
    public OrganizationDTO updateOrganization(Long organizationId, OrganizationDTO organizationRequest) {
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new OrganizationNotFoundException(organizationId));

        mapper.map(organizationRequest, organization);
        organization.setOrgId(organizationId);
        Organization updatedOrganization = organizationRepository.save(organization);

        return mapper.map(updatedOrganization, OrganizationDTO.class);
    }
}
