package com.example.slabiak.appointmentscheduler.service.impl;

import com.example.slabiak.appointmentscheduler.dao.WorkingPlanRepository;
import com.example.slabiak.appointmentscheduler.entity.WorkingPlan;
import com.example.slabiak.appointmentscheduler.model.DayPlan;
import com.example.slabiak.appointmentscheduler.model.TimePeroid;
import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import com.example.slabiak.appointmentscheduler.service.WorkingPlanService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class WorkingPlanServiceImpl implements WorkingPlanService {

    private final WorkingPlanRepository workingPlanRepository;

    public WorkingPlanServiceImpl(WorkingPlanRepository workingPlanRepository) {
        this.workingPlanRepository = workingPlanRepository;
    }

    @Override
    @PreAuthorize("#updateData.id == principal.id")
    public Mono<Void> updateWorkingPlan(WorkingPlan updateData) {
        return workingPlanRepository.findById(updateData.getId())
                .flatMap(workingPlan -> {
                    workingPlan.setMonday(updateData.getMonday());
                    workingPlan.setTuesday(updateData.getTuesday());
                    workingPlan.setWednesday(updateData.getWednesday());
                    workingPlan.setThursday(updateData.getThursday());
                    workingPlan.setFriday(updateData.getFriday());
                    workingPlan.setSaturday(updateData.getSaturday());
                    workingPlan.setSunday(updateData.getSunday());
                    return workingPlanRepository.save(workingPlan);
                }).then();
    }

    @Override
    public Mono<Void> addBreakToWorkingPlan(TimePeroid breakToAdd, int planId, String dayOfWeek) {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> (CustomUserDetails) ctx.getAuthentication().getPrincipal())
                .zipWith(workingPlanRepository.findById(planId))
                .flatMap(tuple -> {
                    CustomUserDetails currentUser = tuple.getT1();
                    WorkingPlan workingPlan = tuple.getT2();
                    if (workingPlan.getId() != currentUser.getId()) {
                        return Mono.error(new org.springframework.security.access.AccessDeniedException("Unauthorized"));
                    }
                    DayPlan dayPlan = workingPlan.getDay(dayOfWeek);
                    dayPlan.getBreaks().add(breakToAdd);
                    workingPlan.setDay(dayOfWeek, dayPlan);
                    return workingPlanRepository.save(workingPlan);
                }).then();
    }

    @Override
    public Mono<Void> deleteBreakFromWorkingPlan(TimePeroid breakToDelete, int planId, String dayOfWeek) {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> (CustomUserDetails) ctx.getAuthentication().getPrincipal())
                .zipWith(workingPlanRepository.findById(planId))
                .flatMap(tuple -> {
                    CustomUserDetails currentUser = tuple.getT1();
                    WorkingPlan workingPlan = tuple.getT2();
                    if (workingPlan.getId() != currentUser.getId()) {
                        return Mono.error(new org.springframework.security.access.AccessDeniedException("Unauthorized"));
                    }
                    DayPlan dayPlan = workingPlan.getDay(dayOfWeek);
                    dayPlan.getBreaks().remove(breakToDelete);
                    workingPlan.setDay(dayOfWeek, dayPlan);
                    return workingPlanRepository.save(workingPlan);
                }).then();
    }


    @Override
    @PreAuthorize("#providerId == principal.id")
    public Mono<WorkingPlan> getWorkingPlanByProviderId(int providerId) {
        return workingPlanRepository.findByProviderId(providerId);
    }
}