package com.fairqueue.reservation.api;

import java.time.Instant;
import java.util.UUID;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.reservation.application.ReservationService;
import com.fairqueue.reservation.infrastructure.ReservationEntity;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/reservations")
public class ReservationController {
    private final ReservationService service;
    public ReservationController(ReservationService service) { this.service = service; }
    @GetMapping public Page<ReservationView> list(@PathVariable UUID organizationId,
            @AuthenticationPrincipal UserEntity user, @RequestParam(defaultValue = "false") boolean allMembers,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return service.list(organizationId, user, allMembers, page, size).map(ReservationView::from);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ReservationView create(@PathVariable UUID organizationId, @AuthenticationPrincipal UserEntity user,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ReservationRequest request) {
        return ReservationView.from(service.create(organizationId, request.resourceId(), user,
                request.startsAt(), request.endsAt(), idempotencyKey));
    }
    @DeleteMapping("/{reservationId}")
    public ReservationView cancel(@PathVariable UUID organizationId, @PathVariable UUID reservationId,
            @AuthenticationPrincipal UserEntity user) {
        return ReservationView.from(service.cancel(organizationId, reservationId, user));
    }
    public record ReservationRequest(@NotNull UUID resourceId, @NotNull Instant startsAt, @NotNull Instant endsAt) { }
    public record ReservationView(UUID id, UUID organizationId, UUID resourceId, UUID userId,
                                  Instant startsAt, Instant endsAt, String status, Instant createdAt) {
        static ReservationView from(ReservationEntity reservation) { return new ReservationView(reservation.getId(), reservation.getOrganizationId(), reservation.getResourceId(), reservation.getUserId(), reservation.getStartsAt(), reservation.getEndsAt(), reservation.getStatus(), reservation.getCreatedAt()); }
    }
}
