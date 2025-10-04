package com.example.slabiak.appointmentscheduler.service.impl;

import com.example.slabiak.appointmentscheduler.dao.AppointmentRepository;
import com.example.slabiak.appointmentscheduler.dao.ExchangeRequestRepository;
import com.example.slabiak.appointmentscheduler.entity.Appointment;
import com.example.slabiak.appointmentscheduler.entity.AppointmentStatus;
import com.example.slabiak.appointmentscheduler.entity.ExchangeRequest;
import com.example.slabiak.appointmentscheduler.entity.ExchangeStatus;
import com.example.slabiak.appointmentscheduler.service.ExchangeService;
import com.example.slabiak.appointmentscheduler.service.NotificationService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Service
public class ExchangeServiceImpl implements ExchangeService {

    private final AppointmentRepository appointmentRepository;
    private final NotificationService notificationService;
    private final ExchangeRequestRepository exchangeRequestRepository;

    public ExchangeServiceImpl(AppointmentRepository appointmentRepository, NotificationService notificationService, ExchangeRequestRepository exchangeRequestRepository) {
        this.appointmentRepository = appointmentRepository;
        this.notificationService = notificationService;
        this.exchangeRequestRepository = exchangeRequestRepository;
    }

    @Override
    public Mono<Boolean> checkIfEligibleForExchange(int userId, int appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .map(appointment -> appointment.getStart().minusHours(24).isAfter(LocalDateTime.now())
                        && appointment.getStatus().equals(AppointmentStatus.SCHEDULED)
                        && appointment.getCustomerId() == userId)
                .defaultIfEmpty(false);
    }

    @Override
    public Flux<Appointment> getEligibleAppointmentsForExchange(int appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .flatMapMany(appointmentToExchange ->
                        appointmentRepository.getEligibleAppointmentsForExchange(
                                LocalDateTime.now().plusHours(24),
                                appointmentToExchange.getCustomerId(),
                                appointmentToExchange.getProviderId(),
                                appointmentToExchange.getWorkId()));
    }

    @Override
    public Mono<Boolean> checkIfExchangeIsPossible(int oldAppointmentId, int newAppointmentId, int userId) {
        Mono<Appointment> oldAppointmentMono = appointmentRepository.findById(oldAppointmentId);
        Mono<Appointment> newAppointmentMono = appointmentRepository.findById(newAppointmentId);

        return Mono.zip(oldAppointmentMono, newAppointmentMono)
                .map(tuple -> {
                    Appointment oldAppointment = tuple.getT1();
                    Appointment newAppointment = tuple.getT2();
                    if (oldAppointment.getCustomerId() == userId) {
                        return oldAppointment.getWorkId().equals(newAppointment.getWorkId())
                                && oldAppointment.getProviderId().equals(newAppointment.getProviderId())
                                && oldAppointment.getStart().minusHours(24).isAfter(LocalDateTime.now())
                                && newAppointment.getStart().minusHours(24).isAfter(LocalDateTime.now());
                    } else {
                        throw new org.springframework.security.access.AccessDeniedException("Unauthorized");
                    }
                }).defaultIfEmpty(false);
    }

    @Override
    public Mono<Boolean> acceptExchange(int exchangeId, int userId) {
        return exchangeRequestRepository.findById(exchangeId)
                .flatMap(exchangeRequest -> {
                    Mono<Appointment> requestorMono = appointmentRepository.findById(exchangeRequest.getRequestorId());
                    Mono<Appointment> requestedMono = appointmentRepository.findById(exchangeRequest.getRequestedId());

                    return Mono.zip(requestorMono, requestedMono)
                            .flatMap(tuple -> {
                                Appointment requestor = tuple.getT1();
                                Appointment requested = tuple.getT2();

                                int tempCustomerId = requestor.getCustomerId();
                                requestor.setCustomerId(requested.getCustomerId());
                                requested.setCustomerId(tempCustomerId);

                                requestor.setStatus(AppointmentStatus.SCHEDULED);
                                exchangeRequest.setStatus(ExchangeStatus.ACCEPTED);

                                Mono<Void> saveRequestor = appointmentRepository.save(requestor).then();
                                Mono<Void> saveRequested = appointmentRepository.save(requested).then();
                                Mono<Void> saveExchange = exchangeRequestRepository.save(exchangeRequest).then();
                                Mono<Void> notification = notificationService.newExchangeAcceptedNotification(exchangeRequest, true);

                                return Mono.when(saveRequestor, saveRequested, saveExchange, notification).thenReturn(true);
                            });
                }).defaultIfEmpty(false);
    }

    @Override
    public Mono<Boolean> rejectExchange(int exchangeId, int userId) {
        return exchangeRequestRepository.findById(exchangeId)
                .flatMap(exchangeRequest -> appointmentRepository.findById(exchangeRequest.getRequestorId())
                        .flatMap(requestor -> {
                            exchangeRequest.setStatus(ExchangeStatus.REJECTED);
                            requestor.setStatus(AppointmentStatus.SCHEDULED);

                            Mono<Void> saveExchange = exchangeRequestRepository.save(exchangeRequest).then();
                            Mono<Void> saveRequestor = appointmentRepository.save(requestor).then();
                            Mono<Void> notification = notificationService.newExchangeRejectedNotification(exchangeRequest, true);

                            return Mono.when(saveExchange, saveRequestor, notification).thenReturn(true);
                        }))
                .defaultIfEmpty(false);
    }

    @Override
    public Mono<Boolean> requestExchange(int oldAppointmentId, int newAppointmentId, int userId) {
        return checkIfExchangeIsPossible(oldAppointmentId, newAppointmentId, userId)
                .flatMap(isPossible -> {
                    if (isPossible) {
                        Mono<Appointment> oldAppointmentMono = appointmentRepository.findById(oldAppointmentId);
                        Mono<Appointment> newAppointmentMono = appointmentRepository.findById(newAppointmentId);

                        return Mono.zip(oldAppointmentMono, newAppointmentMono)
                                .flatMap(tuple -> {
                                    Appointment oldAppointment = tuple.getT1();
                                    Appointment newAppointment = tuple.getT2();

                                    oldAppointment.setStatus(AppointmentStatus.EXCHANGE_REQUESTED);
                                    ExchangeRequest exchangeRequest = new ExchangeRequest(oldAppointment.getId(), newAppointment.getId(), ExchangeStatus.PENDING);

                                    Mono<Void> saveAppointment = appointmentRepository.save(oldAppointment).then();
                                    Mono<Void> saveExchange = exchangeRequestRepository.save(exchangeRequest).then();
                                    Mono<Void> notification = notificationService.newExchangeRequestedNotification(oldAppointment, newAppointment, true);

                                    return Mono.when(saveAppointment, saveExchange, notification).thenReturn(true);
                                });
                    }
                    return Mono.just(false);
                });
    }
}