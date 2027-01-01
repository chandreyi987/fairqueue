package com.fairqueue.waitinglist.infrastructure;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface ReservationRequestRepository extends JpaRepository<ReservationRequestEntity, UUID> {
    Page<ReservationRequestEntity> findAllByOrganizationIdAndUserIdOrderByCreatedAtDesc(UUID organizationId, UUID userId, Pageable pageable);
    List<ReservationRequestEntity> findAllByOrganizationIdAndResourceIdAndStatusAndStartsAtGreaterThanEqualAndEndsAtLessThanEqualOrderByCreatedAtAsc(
            UUID organizationId, UUID resourceId, String status, Instant earliestStart, Instant latestEnd);
    List<ReservationRequestEntity> findAllByStatusAndOfferExpiresAtLessThanEqual(String status, Instant now);
    Optional<ReservationRequestEntity> findByIdAndOrganizationId(UUID id, UUID organizationId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReservationRequestEntity r where r.id = :id and r.organizationId = :organizationId")
    Optional<ReservationRequestEntity> findForUpdate(@Param("id") UUID id, @Param("organizationId") UUID organizationId);
}
