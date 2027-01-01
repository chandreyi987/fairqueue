package com.fairqueue.allocation.application;

import java.time.Duration;
import com.fairqueue.reservation.domain.FairnessPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FairnessConfiguration {
    @Bean FairnessPolicy fairnessPolicy(
            @Value("${fairqueue.allocation.priority-weight:1.0}") double priorityWeight,
            @Value("${fairqueue.allocation.waiting-weight:10.0}") double waitingWeight,
            @Value("${fairqueue.allocation.history-penalty-weight:0.5}") double historyPenaltyWeight,
            @Value("${fairqueue.allocation.waiting-saturation-days:7}") long waitingSaturationDays,
            @Value("${fairqueue.allocation.history-penalty-cap:10}") int historyPenaltyCap) {
        return new FairnessPolicy(priorityWeight, waitingWeight, historyPenaltyWeight,
                Duration.ofDays(waitingSaturationDays), historyPenaltyCap);
    }
}
