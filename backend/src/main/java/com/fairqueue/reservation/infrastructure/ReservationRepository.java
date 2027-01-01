package com.fairqueue.reservation.infrastructure;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<ReservationEntity, UUID> {
    Page<ReservationEntity> findAllByOrganizationIdAndUserIdOrderByStartsAtAsc(UUID organizationId, UUID userId, Pageable pageable);
    Page<ReservationEntity> findAllByOrganizationIdOrderByStartsAtAsc(UUID organizationId, Pageable pageable);
    java.util.Optional<ReservationEntity> findByIdAndOrganizationId(UUID id, UUID organizationId);
    java.util.Optional<ReservationEntity> findByOrganizationIdAndUserIdAndIdempotencyKey(UUID organizationId, UUID userId, String idempotencyKey);
}
