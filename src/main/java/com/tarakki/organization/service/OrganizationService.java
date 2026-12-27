package com.tarakki.organization.service;

import com.tarakki.organization.dto.OrganizationDTO;
import com.tarakki.organization.dto.UserOrganizationDTO;

import java.util.List;
import java.util.UUID;

public interface OrganizationService {
    OrganizationDTO createOrganization(OrganizationDTO organizationRequest);
    OrganizationDTO getOrganizationById(Long organizationId, UUID memberId);
    List<UserOrganizationDTO> getMyOrganizations(UUID memberId);
    boolean existsMemberInOrganization(Long organizationId, UUID memberId);
    OrganizationDTO updateOrganization(Long organizationId, OrganizationDTO organizationRequest);
}
