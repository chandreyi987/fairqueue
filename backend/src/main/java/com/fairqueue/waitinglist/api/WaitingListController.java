package com.fairqueue.waitinglist.api;

import java.time.Instant;
import java.util.UUID;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.reservation.infrastructure.ReservationEntity;
import com.fairqueue.waitinglist.application.WaitingListService;
import com.fairqueue.waitinglist.infrastructure.ReservationRequestEntity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/waiting-list")
public class WaitingListController {
    private final WaitingListService service;
    public WaitingListController(WaitingListService service) { this.service = service; }

    @GetMapping
    public Page<QueueView> list(@PathVariable UUID organizationId, @AuthenticationPrincipal UserEntity user,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return service.list(organizationId, user, page, size).map(QueueView::from);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequestView join(@PathVariable UUID organizationId, @AuthenticationPrincipal UserEntity user,
            @Valid @RequestBody JoinRequest request) {
        return RequestView.from(service.join(organizationId, request.resourceId(), user, request.startsAt(), request.endsAt()));
    }

    @DeleteMapping("/{requestId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable UUID organizationId, @PathVariable UUID requestId, @AuthenticationPrincipal UserEntity user) {
        service.cancelWaitingRequest(organizationId, requestId, user);
    }

    @PostMapping("/{requestId}/accept")
    public ReservationView accept(@PathVariable UUID organizationId, @PathVariable UUID requestId, @AuthenticationPrincipal UserEntity user) {
        return ReservationView.from(service.accept(organizationId, requestId, user));
    }

    @PostMapping("/{requestId}/decline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decline(@PathVariable UUID organizationId, @PathVariable UUID requestId, @AuthenticationPrincipal UserEntity user) {
        service.decline(organizationId, requestId, user);
    }

    public record JoinRequest(@NotNull UUID resourceId, @NotNull Instant startsAt, @NotNull Instant endsAt) { }
    public record RequestView(UUID id, UUID resourceId, Instant startsAt, Instant endsAt, String status,
            Instant createdAt, Instant offerExpiresAt, UUID offeredReservationId) {
        static RequestView from(ReservationRequestEntity request) {
            return new RequestView(request.getId(), request.getResourceId(), request.getStartsAt(), request.getEndsAt(),
                    request.getStatus(), request.getCreatedAt(), request.getOfferExpiresAt(), request.getOfferedReservationId());
        }
    }
    public record QueueView(RequestView request, int position, double score, boolean eligible, String reason) {
        static QueueView from(WaitingListService.QueuePosition position) {
            return new QueueView(RequestView.from(position.request()), position.position(), position.score().total(),
                    position.score().eligible(), position.score().reason());
        }
    }
    public record ReservationView(UUID id, UUID resourceId, Instant startsAt, Instant endsAt, String status) {
        static ReservationView from(ReservationEntity reservation) {
            return new ReservationView(reservation.getId(), reservation.getResourceId(), reservation.getStartsAt(),
                    reservation.getEndsAt(), reservation.getStatus());
        }
    }
}
