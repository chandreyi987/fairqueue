package com.fairqueue.waitinglist.application;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.fairqueue.allocation.infrastructure.FairnessScoreEntity;
import com.fairqueue.allocation.infrastructure.FairnessScoreRepository;
import com.fairqueue.identity.application.ApiProblem;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.notification.application.NotificationService;
import com.fairqueue.organization.application.OrganizationAccess;
import com.fairqueue.reservation.domain.AllocationCandidate;
import com.fairqueue.reservation.domain.FairnessPolicy;
import com.fairqueue.reservation.infrastructure.ReservationEntity;
import com.fairqueue.reservation.infrastructure.ReservationRepository;
import com.fairqueue.resource.infrastructure.ResourceRepository;
import com.fairqueue.waitinglist.infrastructure.ReservationRequestEntity;
import com.fairqueue.waitinglist.infrastructure.ReservationRequestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WaitingListService {
    private static final Duration OFFER_WINDOW = Duration.ofMinutes(15);
    private final ReservationRequestRepository requests;
    private final ReservationRepository reservations;
    private final ResourceRepository resources;
    private final OrganizationAccess access;
    private final FairnessPolicy fairness;
    private final FairnessScoreRepository scores;
    private final NotificationService notifications;

    public WaitingListService(ReservationRequestRepository requests, ReservationRepository reservations,
            ResourceRepository resources, OrganizationAccess access, FairnessPolicy fairness,
            FairnessScoreRepository scores, NotificationService notifications) {
        this.requests = requests; this.reservations = reservations; this.resources = resources;
        this.access = access; this.fairness = fairness; this.scores = scores; this.notifications = notifications;
    }

    @Transactional
    public ReservationRequestEntity join(UUID organizationId, UUID resourceId, UserEntity user, Instant startsAt, Instant endsAt) {
        access.requireMember(organizationId, user.getId());
        startsAt = startsAt.truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        endsAt = endsAt.truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        if (!startsAt.isBefore(endsAt) || !startsAt.isAfter(Instant.now()))
            throw new ApiProblem("invalid_interval", 400, "Waiting-list interval must be valid and start in the future.");
        var resource = resources.findForAdministration(resourceId, organizationId)
                .orElseThrow(() -> ApiProblem.notFound("Resource not found."));
        if (!resource.isActive()) throw ApiProblem.conflict("Resource is not active.");
        if (!reservations.hasActiveOverlap(resourceId, startsAt, endsAt))
            throw ApiProblem.conflict("The requested interval is currently available; create a reservation instead.");
        var request = requests.save(new ReservationRequestEntity(organizationId, resourceId, user.getId(), startsAt, endsAt, 0));
        notifications.create(organizationId, user.getId(), "WAITLISTED", "Added to waiting list",
                "Your request is waiting for " + resource.getName() + ".", request.getId());
        return request;
    }

    @Transactional(readOnly = true)
    public Page<QueuePosition> list(UUID organizationId, UserEntity user, int page, int size) {
        access.requireMember(organizationId, user.getId());
        var requestPage = requests.findAllByOrganizationIdAndUserIdOrderByCreatedAtDesc(organizationId, user.getId(),
                PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 100)));
        return requestPage.map(request -> {
            var queue = requests.findAllByOrganizationIdAndResourceIdAndStatusAndStartsAtGreaterThanEqualAndEndsAtLessThanEqualOrderByCreatedAtAsc(
                    organizationId, request.getResourceId(), "WAITLISTED", request.getStartsAt(), request.getEndsAt());
            var ranked = rank(queue, Instant.now());
            var index = java.util.stream.IntStream.range(0, ranked.size())
                    .filter(i -> ranked.get(i).candidate().requestId().equals(request.getId())).findFirst().orElse(-1);
            var score = index >= 0 ? ranked.get(index).score() : fairness.explain(candidate(request), Instant.now());
            return new QueuePosition(request, index + 1, score);
        });
    }

    @Transactional
    public ReservationEntity accept(UUID organizationId, UUID requestId, UserEntity user) {
        access.requireMember(organizationId, user.getId());
        var request = requests.findForUpdate(requestId, organizationId).orElseThrow(() -> ApiProblem.notFound("Waiting-list request not found."));
        requireOwner(request, user);
        if (!"OFFERED".equals(request.getStatus())) throw ApiProblem.conflict("This request has no active offer.");
        if (!request.getOfferExpiresAt().isAfter(Instant.now())) {
            throw ApiProblem.conflict("This offer expired.");
        }
        var reservation = reservations.findByIdAndOrganizationId(request.getOfferedReservationId(), organizationId)
                .orElseThrow(() -> ApiProblem.notFound("Reservation offer not found."));
        reservation.confirmOffer(); request.allocate();
        notifications.create(organizationId, user.getId(), "RESERVATION_CONFIRMED", "Reservation confirmed",
                "You accepted the newly available reservation.", reservation.getId());
        return reservation;
    }

    @Transactional
    public void decline(UUID organizationId, UUID requestId, UserEntity user) {
        access.requireMember(organizationId, user.getId());
        var request = requests.findForUpdate(requestId, organizationId).orElseThrow(() -> ApiProblem.notFound("Waiting-list request not found."));
        requireOwner(request, user);
        if (!"OFFERED".equals(request.getStatus())) throw ApiProblem.conflict("This request has no active offer.");
        var start = request.getStartsAt(); var end = request.getEndsAt(); var resourceId = request.getResourceId();
        var reservation = reservations.findByIdAndOrganizationId(request.getOfferedReservationId(), organizationId)
                .orElseThrow(() -> ApiProblem.notFound("Reservation offer not found."));
        reservation.cancel(); request.decline(); reservations.flush();
        notifications.create(organizationId, user.getId(), "OFFER_DECLINED", "Offer declined",
                "You declined the reservation offer.", request.getId());
        offerNext(organizationId, resourceId, start, end);
    }

    @Transactional
    public void cancelWaitingRequest(UUID organizationId, UUID requestId, UserEntity user) {
        access.requireMember(organizationId, user.getId());
        var request = requests.findForUpdate(requestId, organizationId).orElseThrow(() -> ApiProblem.notFound("Waiting-list request not found."));
        requireOwner(request, user);
        if (!"WAITLISTED".equals(request.getStatus())) throw ApiProblem.conflict("Only a waiting request can be cancelled here.");
        request.decline();
    }

    @Transactional
    public void offerNext(UUID organizationId, UUID resourceId, Instant slotStart, Instant slotEnd) {
        var resource = resources.findForAdministration(resourceId, organizationId).orElse(null);
        if (resource == null || !resource.isActive()) return;
        var waiting = requests.findAllByOrganizationIdAndResourceIdAndStatusAndStartsAtGreaterThanEqualAndEndsAtLessThanEqualOrderByCreatedAtAsc(
                organizationId, resourceId, "WAITLISTED", slotStart, slotEnd);
        var ranked = rank(waiting, Instant.now());
        for (var entry : ranked) {
            var score = entry.score();
            scores.save(new FairnessScoreEntity(organizationId, entry.candidate().requestId(), score.total(),
                    score.priorityComponent(), score.waitingComponent(), score.historyPenalty(), score.reason()));
            if (!score.eligible()) continue;
            var request = waiting.stream().filter(item -> item.getId().equals(entry.candidate().requestId())).findFirst().orElseThrow();
            var hold = reservations.saveAndFlush(ReservationEntity.offer(organizationId, resourceId, request.getUserId(), request.getStartsAt(), request.getEndsAt()));
            var now = Instant.now(); var expires = now.plus(OFFER_WINDOW);
            request.offer(hold.getId(), now, expires);
            notifications.create(organizationId, request.getUserId(), "RESERVATION_OFFER", "A resource is available",
                    "Your request for " + resource.getName() + " is at the front of the queue. Accept by " + expires + ". "
                            + explain(score), request.getId());
            return;
        }
    }

    @Transactional
    public void expireOffers() {
        var expired = requests.findAllByStatusAndOfferExpiresAtLessThanEqual("OFFERED", Instant.now());
        for (var listed : expired) {
            var request = requests.findForUpdate(listed.getId(), listed.getOrganizationId()).orElse(null);
            if (request == null || !"OFFERED".equals(request.getStatus()) || request.getOfferExpiresAt().isAfter(Instant.now())) continue;
            expireOne(request);
        }
    }

    private void expireOne(ReservationRequestEntity request) {
        var start = request.getStartsAt(); var end = request.getEndsAt(); var resourceId = request.getResourceId();
        var hold = reservations.findByIdAndOrganizationId(request.getOfferedReservationId(), request.getOrganizationId()).orElse(null);
        if (hold != null) hold.expireOffer();
        request.expire(); reservations.flush();
        notifications.create(request.getOrganizationId(), request.getUserId(), "OFFER_EXPIRED", "Offer expired",
                "The reservation offer expired before it was accepted.", request.getId());
        offerNext(request.getOrganizationId(), resourceId, start, end);
    }

    private List<FairnessPolicy.RankedCandidate> rank(List<ReservationRequestEntity> queue, Instant now) {
        var candidates = queue.stream().map(this::candidate).toList();
        return fairness.rank(candidates, now);
    }
    private AllocationCandidate candidate(ReservationRequestEntity request) {
        var eligible = !reservations.hasActiveOverlap(request.getResourceId(), request.getStartsAt(), request.getEndsAt());
        return new AllocationCandidate(request.getId(), request.getPriority(), request.getCreatedAt(),
                (int) Math.min(Integer.MAX_VALUE, reservations.countPriorAllocations(request.getOrganizationId(), request.getUserId())), eligible);
    }
    private String explain(FairnessPolicy.Score score) {
        return "Priority +" + score.priorityComponent() + ", waiting +" + score.waitingComponent()
                + ", prior allocation penalty -" + score.historyPenalty() + ".";
    }
    private void requireOwner(ReservationRequestEntity request, UserEntity user) {
        if (!request.getUserId().equals(user.getId())) throw ApiProblem.forbidden();
    }
    public record QueuePosition(ReservationRequestEntity request, int position, FairnessPolicy.Score score) { }
}
