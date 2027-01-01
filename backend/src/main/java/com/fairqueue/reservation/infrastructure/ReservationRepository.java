package com.fairqueue.reservation.infrastructure;

import java.util.UUID;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<ReservationEntity, UUID> {
    Page<ReservationEntity> findAllByOrganizationIdAndUserIdOrderByStartsAtAsc(UUID organizationId, UUID userId, Pageable pageable);
    Page<ReservationEntity> findAllByOrganizationIdOrderByStartsAtAsc(UUID organizationId, Pageable pageable);
    java.util.Optional<ReservationEntity> findByIdAndOrganizationId(UUID id, UUID organizationId);
    java.util.Optional<ReservationEntity> findByOrganizationIdAndUserIdAndIdempotencyKey(UUID organizationId, UUID userId, String idempotencyKey);
    @Query("select (count(r) > 0) from ReservationEntity r where r.resourceId = :resourceId "
            + "and r.status in ('CONFIRMED','OFFERED') and r.startsAt < :endsAt and r.endsAt > :startsAt")
    boolean hasActiveOverlap(@Param("resourceId") UUID resourceId, @Param("startsAt") Instant startsAt, @Param("endsAt") Instant endsAt);
    @Query("select count(r) from ReservationEntity r where r.organizationId = :organizationId "
            + "and r.userId = :userId and r.status in ('CONFIRMED','CANCELLED')")
    long countPriorAllocations(@Param("organizationId") UUID organizationId, @Param("userId") UUID userId);
}
