package com.example.slabiak.appointmentscheduler.service;

import com.example.slabiak.appointmentscheduler.entity.Appointment;
import com.example.slabiak.appointmentscheduler.entity.ChatMessage;
import com.example.slabiak.appointmentscheduler.entity.Work;
import com.example.slabiak.appointmentscheduler.model.TimePeroid;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.LocalDateTime;

public interface AppointmentService {
    Mono<Void> createNewAppointment(int workId, int providerId, int customerId, LocalDateTime start);

    Mono<Void> updateAppointment(Appointment appointment);

    Mono<Void> updateUserAppointmentsStatuses(int userId);

    Mono<Void> updateAllAppointmentsStatuses();

    Mono<Void> updateAppointmentsStatusesWithExpiredExchangeRequest();

    Mono<Void> deleteAppointmentById(int appointmentId);

    Mono<Appointment> getAppointmentByIdWithAuthorization(int id);

    Mono<Appointment> getAppointmentById(int id);

    Flux<Appointment> getAllAppointments();

    Flux<Appointment> getAppointmentByCustomerId(int customerId);

    Flux<Appointment> getAppointmentByProviderId(int providerId);

    Flux<Appointment> getAppointmentsByProviderAtDay(int providerId, LocalDate day);

    Flux<Appointment> getAppointmentsByCustomerAtDay(int providerId, LocalDate day);

    Flux<Appointment> getConfirmedAppointmentsByCustomerId(int customerId);

    Flux<Appointment> getCanceledAppointmentsByCustomerIdForCurrentMonth(int userId);

    Flux<TimePeroid> getAvailableHours(int providerId, int customerId, int workId, LocalDate date);

    Flux<TimePeroid> calculateAvailableHours(Flux<TimePeroid> availableTimePeroids, Work work);

    Flux<TimePeroid> excludeAppointmentsFromTimePeroids(Flux<TimePeroid> peroids, Flux<Appointment> appointments);

    Mono<String> getCancelNotAllowedReason(int userId, int appointmentId);

    Mono<Void> cancelUserAppointmentById(int appointmentId, int userId);

    Mono<Boolean> isCustomerAllowedToRejectAppointment(int customerId, int appointmentId);

    Mono<Boolean> requestAppointmentRejection(int appointmentId, int customerId);

    Mono<Boolean> requestAppointmentRejection(String token);

    Mono<Boolean> isProviderAllowedToAcceptRejection(int providerId, int appointmentId);

    Mono<Boolean> acceptRejection(int appointmentId, int providerId);

    Mono<Boolean> acceptRejection(String token);


    Mono<Void> addMessageToAppointmentChat(int appointmentId, int authorId, ChatMessage chatMessage);

    Mono<Long> getNumberOfCanceledAppointmentsForUser(int userId);

    Mono<Long> getNumberOfScheduledAppointmentsForUser(int userId);


    Mono<Boolean> isAvailable(int workId, int providerId, int customerId, LocalDateTime start);
}
