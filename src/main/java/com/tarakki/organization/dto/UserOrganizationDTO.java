package com.tarakki.organization.dto;

import com.tarakki.organization.enums.MemberAccountStatus;
import com.tarakki.organization.enums.OrgMemberRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@EqualsAndHashCode
@Builder(toBuilder = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserOrganizationDTO {
    private Long orgId;
    private String orgName;
    private Long orgMemberId;
    private OrgMemberRole orgMemberRole;
    private MemberAccountStatus memberAccountStatus;
    private LocalDateTime createdAt;
}
