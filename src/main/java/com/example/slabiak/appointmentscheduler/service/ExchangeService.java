package com.example.slabiak.appointmentscheduler.service;

import com.example.slabiak.appointmentscheduler.entity.Appointment;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ExchangeService {

    Mono<Boolean> checkIfEligibleForExchange(int userId, int appointmentId);

    Flux<Appointment> getEligibleAppointmentsForExchange(int appointmentId);

    Mono<Boolean> checkIfExchangeIsPossible(int oldAppointmentId, int newAppointmentId, int userId);

    Mono<Boolean> acceptExchange(int exchangeId, int userId);

    Mono<Boolean> rejectExchange(int exchangeId, int userId);

    Mono<Boolean> requestExchange(int oldAppointmentId, int newAppointmentId, int userId);
}
