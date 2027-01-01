package com.fairqueue.reservation.application;

import java.time.Instant;
import java.util.UUID;
import com.fairqueue.identity.application.ApiProblem;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.organization.application.OrganizationAccess;
import com.fairqueue.reservation.infrastructure.ReservationEntity;
import com.fairqueue.reservation.infrastructure.ReservationRepository;
import com.fairqueue.resource.infrastructure.ResourceRepository;
import com.fairqueue.waitinglist.application.WaitingListService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {
    private final ReservationRepository reservations;
    private final ResourceRepository resources;
    private final OrganizationAccess access;
    private final WaitingListService waitingList;
    public ReservationService(ReservationRepository reservations, ResourceRepository resources, OrganizationAccess access, WaitingListService waitingList) {
        this.reservations = reservations; this.resources = resources; this.access = access; this.waitingList = waitingList;
    }
    @Transactional
    public ReservationEntity create(UUID orgId, UUID resourceId, UserEntity user, Instant startsAt, Instant endsAt, String key) {
        access.requireMember(orgId, user.getId());
        // PostgreSQL timestamptz stores microsecond precision; canonicalize before idempotency comparisons.
        startsAt = startsAt.truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        endsAt = endsAt.truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        if (!startsAt.isBefore(endsAt)) throw new ApiProblem("invalid_interval", 400, "Reservation start must be before its end.");
        if (!startsAt.isAfter(Instant.now())) throw new ApiProblem("invalid_interval", 400, "Reservation must start in the future.");
        var normalizedKey = key == null || key.isBlank() ? null : key.strip();
        if (normalizedKey != null && normalizedKey.length() > 128) throw new ApiProblem("invalid_idempotency_key", 400, "Idempotency key must be at most 128 characters.");
        if (normalizedKey != null) {
            var existing = reservations.findByOrganizationIdAndUserIdAndIdempotencyKey(orgId, user.getId(), normalizedKey);
            if (existing.isPresent()) {
                var prior = existing.get();
                if (prior.getResourceId().equals(resourceId) && prior.getStartsAt().equals(startsAt) && prior.getEndsAt().equals(endsAt)) return prior;
                throw ApiProblem.conflict("Idempotency key was already used for a different reservation request.");
            }
        }
        var resource = resources.findForReservation(resourceId, orgId)
                .orElseThrow(() -> ApiProblem.notFound("Resource not found."));
        if (!resource.isActive()) throw ApiProblem.conflict("Resource is not active.");
        try {
            return reservations.saveAndFlush(new ReservationEntity(orgId, resourceId, user.getId(), startsAt, endsAt, normalizedKey));
        } catch (DataIntegrityViolationException exception) {
            throw ApiProblem.conflict("That resource is already reserved for part of this time range.");
        }
    }
    @Transactional(readOnly = true)
    public Page<ReservationEntity> list(UUID orgId, UserEntity user, boolean allMembers, int page, int size) {
        var member = access.requireMember(orgId, user.getId());
        var pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("startsAt").ascending());
        if (allMembers) {
            if (!"ADMIN".equals(member.getRole())) throw ApiProblem.forbidden();
            return reservations.findAllByOrganizationIdOrderByStartsAtAsc(orgId, pageable);
        }
        return reservations.findAllByOrganizationIdAndUserIdOrderByStartsAtAsc(orgId, user.getId(), pageable);
    }
    @Transactional
    public ReservationEntity cancel(UUID orgId, UUID reservationId, UserEntity user) {
        var member = access.requireMember(orgId, user.getId());
        var reservation = reservations.findByIdAndOrganizationId(reservationId, orgId)
                .orElseThrow(() -> ApiProblem.notFound("Reservation not found."));
        if (!reservation.getUserId().equals(user.getId()) && !"ADMIN".equals(member.getRole())) throw ApiProblem.forbidden();
        if ("CONFIRMED".equals(reservation.getStatus())) {
            reservation.cancel();
            reservations.flush();
            waitingList.offerNext(orgId, reservation.getResourceId(), reservation.getStartsAt(), reservation.getEndsAt());
        }
        return reservation;
    }
}
