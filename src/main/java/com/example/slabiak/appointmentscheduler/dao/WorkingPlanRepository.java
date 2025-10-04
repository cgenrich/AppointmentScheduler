package com.example.slabiak.appointmentscheduler.dao;

import com.example.slabiak.appointmentscheduler.entity.WorkingPlan;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Mono;

public interface WorkingPlanRepository extends R2dbcRepository<WorkingPlan, Integer> {
    Mono<WorkingPlan> findByProviderId(int providerId);
}
