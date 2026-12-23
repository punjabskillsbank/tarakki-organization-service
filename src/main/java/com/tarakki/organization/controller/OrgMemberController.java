package com.tarakki.organization.controller;

import com.tarakki.common.audit.annotation.Auditable;
import com.tarakki.organization.dto.OrgMemberDTO;
import com.tarakki.organization.dto.OrgMemberUpdateRequest;
import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.enums.OrgPermission;
import com.tarakki.organization.service.OrgMemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organizations/{orgId}/members")
@RequiredArgsConstructor
public class OrgMemberController {

    private final OrgMemberService orgMemberService;

    @PreAuthorize("@access.hasOrgPermission(#orgId, '" + OrgPermission.Names.CAN_INVITE_ORGANIZATION_MEMBER + "')")
    @PostMapping
    public ResponseEntity<OrgMemberDTO> addMemberToOrg(@Valid @RequestBody OrgMemberDTO orgMemberDto,
            @PathVariable Long orgId) {

        OrgMemberDTO response = orgMemberService.addMemberToOrg(orgMemberDto, orgId);

        return new ResponseEntity<>(response, HttpStatus.CREATED);

    }

    @PreAuthorize("@access.hasOrgPermission(#orgId, '" + OrgPermission.Names.CAN_LIST_ORGANIZATION_MEMBER + "')")
    @GetMapping
    public ResponseEntity<List<OrgMemberDTO>> getMembersByOrgId(@PathVariable Long orgId) {

        List<OrgMemberDTO> response = orgMemberService.getMembersByOrgId(orgId);

        return new ResponseEntity<>(response, HttpStatus.OK);

    }

    @PreAuthorize("@access.hasOrgPermission(#orgId, '" + OrgPermission.Names.CAN_READ_ORGANIZATION_MEMBER + "')")
    @GetMapping("/{orgMemberId}")
    public ResponseEntity<OrgMemberDTO> getOrgMemberById(@PathVariable Long orgId, @PathVariable Long orgMemberId) {

        OrgMemberDTO response = orgMemberService.getOrgMemberById(orgMemberId, orgId);

        return new ResponseEntity<>(response, HttpStatus.OK);

    }

    @PreAuthorize("@access.hasOrgPermission(#orgId, '" + OrgPermission.Names.CAN_UPDATE_ORGANIZATION_MEMBER + "')")
    @Auditable(eventName = "ORG_MEMBER_UPDATED", entityName = "ORG_MEMBER", entityClass = OrgMember.class, entityIdArgSpel = "#orgMemberId")
    @PatchMapping("/{orgMemberId}")
    public ResponseEntity<OrgMemberDTO> updateOrgMember(@PathVariable Long orgMemberId, @PathVariable Long orgId,
            @Valid @RequestBody OrgMemberUpdateRequest updateRequest) {

        OrgMemberDTO response = orgMemberService.updateOrgMember(orgMemberId, orgId, updateRequest);

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PreAuthorize("@access.hasOrgPermission(#orgId, '" + OrgPermission.Names.CAN_REMOVE_ORGANIZATION_MEMBER + "')")
    @Auditable(eventName = "ORG_MEMBER_DELETED", entityName = "ORG_MEMBER", entityClass = OrgMember.class, entityIdArgSpel = "#orgMemberId")
    @DeleteMapping("/{orgMemberId}")
    public ResponseEntity<Void> deleteOrgMember(@PathVariable Long orgMemberId, @PathVariable Long orgId) {
        orgMemberService.deleteOrgMember(orgMemberId, orgId);

        return ResponseEntity.noContent().build();
    }

}
