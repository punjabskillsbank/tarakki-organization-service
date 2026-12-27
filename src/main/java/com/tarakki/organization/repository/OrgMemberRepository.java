package com.tarakki.organization.repository;

import com.tarakki.organization.entity.OrgMember;
import com.tarakki.organization.enums.MemberAccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrgMemberRepository extends JpaRepository<OrgMember, Long> {

    List<OrgMember> findByOrgId(Long orgId);

    Optional<OrgMember> findByOrgMemberIdAndOrgId(Long orgMemberId, Long orgId);

    List<OrgMember> findByMemberId(UUID memberId);

    List<OrgMember> findByMemberIdAndMemberAccountStatus(UUID memberId, MemberAccountStatus memberAccountStatus);

    Optional<OrgMember> findByOrgIdAndMemberIdAndMemberAccountStatus(
            Long orgId,
            UUID memberId,
            MemberAccountStatus memberAccountStatus);

    void deleteOrgMemberByOrgMemberId(Long orgMemberId ,Long orgId);
}
