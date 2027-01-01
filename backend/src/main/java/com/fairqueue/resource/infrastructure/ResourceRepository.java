package com.fairqueue.resource.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface ResourceRepository extends JpaRepository<ResourceEntity, UUID> {
    Page<ResourceEntity> findAllByOrganizationIdAndActiveTrue(UUID organizationId, Pageable pageable);
    Optional<ResourceEntity> findByIdAndOrganizationId(UUID id, UUID organizationId);
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select r from ResourceEntity r where r.id = :id and r.organizationId = :organizationId")
    Optional<ResourceEntity> findForReservation(@Param("id") UUID id, @Param("organizationId") UUID organizationId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ResourceEntity r where r.id = :id and r.organizationId = :organizationId")
    Optional<ResourceEntity> findForAdministration(@Param("id") UUID id, @Param("organizationId") UUID organizationId);
}
