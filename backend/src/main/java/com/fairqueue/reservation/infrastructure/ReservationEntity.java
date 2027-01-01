package com.fairqueue.reservation.infrastructure;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reservation")
public class ReservationEntity {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "resource_id", nullable = false) private UUID resourceId;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "starts_at", nullable = false) private Instant startsAt;
    @Column(name = "ends_at", nullable = false) private Instant endsAt;
    @Column(nullable = false, length = 24) private String status;
    @Column(name = "idempotency_key", length = 128) private String idempotencyKey;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected ReservationEntity() { }
    public ReservationEntity(UUID organizationId, UUID resourceId, UUID userId, Instant startsAt, Instant endsAt, String idempotencyKey) {
        this.id = UUID.randomUUID(); this.organizationId = organizationId; this.resourceId = resourceId;
        this.userId = userId; this.startsAt = startsAt; this.endsAt = endsAt;
        this.status = "CONFIRMED"; this.createdAt = Instant.now(); this.idempotencyKey = idempotencyKey;
    }
    public static ReservationEntity offer(UUID organizationId, UUID resourceId, UUID userId, Instant startsAt, Instant endsAt) {
        var reservation = new ReservationEntity(organizationId, resourceId, userId, startsAt, endsAt, null);
        reservation.status = "OFFERED";
        return reservation;
    }
    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getResourceId() { return resourceId; }
    public UUID getUserId() { return userId; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public String getStatus() { return status; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
    public void cancel() { this.status = "CANCELLED"; }
    public void confirmOffer() {
        if (!"OFFERED".equals(status)) throw new IllegalStateException("Only an offered reservation can be accepted.");
        this.status = "CONFIRMED";
    }
    public void expireOffer() {
        if ("OFFERED".equals(status)) this.status = "EXPIRED";
    }
}
