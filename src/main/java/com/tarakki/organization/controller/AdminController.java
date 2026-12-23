package com.tarakki.organization.controller;

import com.tarakki.organization.dto.AdminOrganizationDTO;
import com.tarakki.organization.enums.OrgPermission;
import com.tarakki.organization.service.AdminOrganizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/organizations")
@RequiredArgsConstructor
public class AdminController {

    private final AdminOrganizationService adminOrganizationService;

    @PreAuthorize("hasAuthority('" + OrgPermission.Names.CAN_OVERVIEW_ORGANIZATION_ADMIN + "')")
    @GetMapping("/")
    public ResponseEntity<List<AdminOrganizationDTO>> getAllOrganizations() {
        List<AdminOrganizationDTO> organizations = adminOrganizationService.getAllOrganizations();
        return new ResponseEntity<>(organizations, HttpStatus.OK);
    }
}