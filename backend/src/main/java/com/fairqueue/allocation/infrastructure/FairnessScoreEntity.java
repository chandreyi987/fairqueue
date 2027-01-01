package com.fairqueue.allocation.infrastructure;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "fairness_score")
public class FairnessScoreEntity {
    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "reservation_request_id", nullable = false) private UUID requestId;
    @Column(nullable = false) private double score;
    @Column(name = "priority_component", nullable = false) private double priorityComponent;
    @Column(name = "waiting_component", nullable = false) private double waitingComponent;
    @Column(name = "history_penalty", nullable = false) private double historyPenalty;
    @Column(name = "eligibility_reason", nullable = false, length = 160) private String eligibilityReason;
    @Column(name = "calculated_at", nullable = false) private Instant calculatedAt;
    protected FairnessScoreEntity() { }
    public FairnessScoreEntity(UUID organizationId, UUID requestId, double score, double priorityComponent,
                               double waitingComponent, double historyPenalty, String eligibilityReason) {
        this.id = UUID.randomUUID(); this.organizationId = organizationId; this.requestId = requestId;
        this.score = score; this.priorityComponent = priorityComponent; this.waitingComponent = waitingComponent;
        this.historyPenalty = historyPenalty; this.eligibilityReason = eligibilityReason; this.calculatedAt = Instant.now();
    }
}
