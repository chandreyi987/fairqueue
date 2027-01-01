package com.fairqueue.resource.infrastructure;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "resource")
public class ResourceEntity {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(nullable = false, length = 160) private String name;
    @Column(nullable = false, length = 80) private String category;
    @Column(nullable = false) private int capacity;
    @Column(nullable = false) private boolean active;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    protected ResourceEntity() { }
    public ResourceEntity(UUID organizationId, String name, String category, int capacity) {
        var now = Instant.now(); this.id = UUID.randomUUID(); this.organizationId = organizationId;
        this.name = name; this.category = category; this.capacity = capacity; this.active = true;
        this.createdAt = now; this.updatedAt = now;
    }
    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getCapacity() { return capacity; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void update(String name, String category, int capacity) {
        this.name = name; this.category = category; this.capacity = capacity; this.updatedAt = Instant.now();
    }
    public void deactivate() { this.active = false; this.updatedAt = Instant.now(); }
}
