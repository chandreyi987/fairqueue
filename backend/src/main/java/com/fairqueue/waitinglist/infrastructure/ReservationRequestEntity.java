package com.fairqueue.waitinglist.infrastructure;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reservation_request")
public class ReservationRequestEntity {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "resource_id", nullable = false) private UUID resourceId;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "starts_at", nullable = false) private Instant startsAt;
    @Column(name = "ends_at", nullable = false) private Instant endsAt;
    @Column(nullable = false) private int priority;
    @Column(nullable = false, length = 24) private String status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "offered_at") private Instant offeredAt;
    @Column(name = "offer_expires_at") private Instant offerExpiresAt;
    @Column(name = "offered_reservation_id") private UUID offeredReservationId;
    protected ReservationRequestEntity() { }
    public ReservationRequestEntity(UUID organizationId, UUID resourceId, UUID userId,
                                    Instant startsAt, Instant endsAt, int priority) {
        this.id = UUID.randomUUID(); this.organizationId = organizationId; this.resourceId = resourceId;
        this.userId = userId; this.startsAt = startsAt; this.endsAt = endsAt; this.priority = priority;
        this.status = "WAITLISTED"; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getResourceId() { return resourceId; }
    public UUID getUserId() { return userId; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public int getPriority() { return priority; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getOfferedAt() { return offeredAt; }
    public Instant getOfferExpiresAt() { return offerExpiresAt; }
    public UUID getOfferedReservationId() { return offeredReservationId; }
    public void offer(UUID reservationId, Instant offeredAt, Instant expiresAt) {
        this.status = "OFFERED"; this.offeredReservationId = reservationId;
        this.offeredAt = offeredAt; this.offerExpiresAt = expiresAt;
    }
    public void allocate() { this.status = "ALLOCATED"; }
    public void decline() { this.status = "DECLINED"; }
    public void expire() { this.status = "EXPIRED"; }
}
