package com.fairqueue.organization.infrastructure;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "organization_member", uniqueConstraints = @UniqueConstraint(columnNames = {"organization_id", "user_id"}))
public class OrganizationMemberEntity {
    @EmbeddedId private OrganizationMemberId id;
    @Column(nullable = false, length = 32) private String role;
    @Column(name = "joined_at", nullable = false) private Instant joinedAt;
    protected OrganizationMemberEntity() { }
    public OrganizationMemberEntity(UUID organizationId, UUID userId, String role) {
        this.id = new OrganizationMemberId(organizationId, userId);
        this.role = role; this.joinedAt = Instant.now();
    }
    public String getRole() { return role; }
    public UUID getOrganizationId() { return id.getOrganizationId(); }
}
