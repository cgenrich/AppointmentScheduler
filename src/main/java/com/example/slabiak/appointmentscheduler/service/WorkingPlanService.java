package com.example.slabiak.appointmentscheduler.service;

import com.example.slabiak.appointmentscheduler.entity.WorkingPlan;
import com.example.slabiak.appointmentscheduler.model.TimePeroid;
import reactor.core.publisher.Mono;

public interface WorkingPlanService {
    Mono<Void> updateWorkingPlan(WorkingPlan workingPlan);

    Mono<Void> addBreakToWorkingPlan(TimePeroid breakToAdd, int planId, String dayOfWeek);

    Mono<Void> deleteBreakFromWorkingPlan(TimePeroid breakToDelete, int planId, String dayOfWeek);

    Mono<WorkingPlan> getWorkingPlanByProviderId(int providerId);
}
