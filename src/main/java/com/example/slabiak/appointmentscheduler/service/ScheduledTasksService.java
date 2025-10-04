package com.example.slabiak.appointmentscheduler.service;

import reactor.core.publisher.Mono;

public interface ScheduledTasksService {
    Mono<Void> updateAllAppointmentsStatuses();

    Mono<Void> issueInvoicesForCurrentMonth();
}
