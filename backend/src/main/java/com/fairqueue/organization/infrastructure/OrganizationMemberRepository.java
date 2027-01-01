package com.fairqueue.organization.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationMemberRepository extends JpaRepository<OrganizationMemberEntity, UUID> {
    Optional<OrganizationMemberEntity> findById_OrganizationIdAndId_UserId(UUID organizationId, UUID userId);
    java.util.List<OrganizationMemberEntity> findAllById_UserId(UUID userId);
}
