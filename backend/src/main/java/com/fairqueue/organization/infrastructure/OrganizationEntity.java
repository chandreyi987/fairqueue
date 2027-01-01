package com.fairqueue.organization.infrastructure;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "organization")
public class OrganizationEntity {
    @Id private UUID id;
    @Column(nullable = false, length = 160) private String name;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected OrganizationEntity() { }
    public OrganizationEntity(String name) { this.id = UUID.randomUUID(); this.name = name; this.createdAt = Instant.now(); }
    public UUID getId() { return id; }
    public String getName() { return name; }
}
