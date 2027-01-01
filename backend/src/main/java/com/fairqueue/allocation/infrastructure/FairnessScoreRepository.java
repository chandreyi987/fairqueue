package com.fairqueue.allocation.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FairnessScoreRepository extends JpaRepository<FairnessScoreEntity, UUID> { }
