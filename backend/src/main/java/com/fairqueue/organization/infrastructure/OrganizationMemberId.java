package com.fairqueue.organization.infrastructure;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class OrganizationMemberId implements Serializable {
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "user_id", nullable = false) private UUID userId;
    protected OrganizationMemberId() { }
    public OrganizationMemberId(UUID organizationId, UUID userId) { this.organizationId = organizationId; this.userId = userId; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getUserId() { return userId; }
    @Override public boolean equals(Object other) {
        return other instanceof OrganizationMemberId that && Objects.equals(organizationId, that.organizationId) && Objects.equals(userId, that.userId);
    }
    @Override public int hashCode() { return Objects.hash(organizationId, userId); }
}
