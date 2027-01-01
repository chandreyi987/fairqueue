package com.fairqueue.organization.application;

import java.util.UUID;
import com.fairqueue.identity.application.ApiProblem;
import com.fairqueue.organization.infrastructure.OrganizationMemberEntity;
import com.fairqueue.organization.infrastructure.OrganizationMemberRepository;
import org.springframework.stereotype.Service;

@Service
public class OrganizationAccess {
    private final OrganizationMemberRepository memberships;
    public OrganizationAccess(OrganizationMemberRepository memberships) { this.memberships = memberships; }
    public OrganizationMemberEntity requireMember(UUID organizationId, UUID userId) {
        return memberships.findById_OrganizationIdAndId_UserId(organizationId, userId).orElseThrow(ApiProblem::forbidden);
    }
    public void requireAdmin(UUID organizationId, UUID userId) {
        if (!"ADMIN".equals(requireMember(organizationId, userId).getRole())) throw ApiProblem.forbidden();
    }
}
