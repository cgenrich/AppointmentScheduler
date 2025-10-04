package com.example.slabiak.appointmentscheduler.service.impl;

import com.example.slabiak.appointmentscheduler.dao.AppointmentRepository;
import com.example.slabiak.appointmentscheduler.dao.ChatMessageRepository;
import com.example.slabiak.appointmentscheduler.entity.*;
import com.example.slabiak.appointmentscheduler.entity.user.User;
import com.example.slabiak.appointmentscheduler.entity.user.provider.Provider;
import com.example.slabiak.appointmentscheduler.exception.AppointmentNotFoundException;
import com.example.slabiak.appointmentscheduler.model.DayPlan;
import com.example.slabiak.appointmentscheduler.model.TimePeroid;
import com.example.slabiak.appointmentscheduler.service.*;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class AppointmentServiceImpl implements AppointmentService {

    private final int NUMBER_OF_ALLOWED_CANCELATIONS_PER_MONTH = 1;
    private final AppointmentRepository appointmentRepository;
    private final UserService userService;
    private final WorkService workService;
    private final ChatMessageRepository chatMessageRepository;
    private final NotificationService notificationService;
    private final JwtTokenService jwtTokenService;

    public AppointmentServiceImpl(AppointmentRepository appointmentRepository, UserService userService, WorkService workService, ChatMessageRepository chatMessageRepository, NotificationService notificationService, JwtTokenServiceImpl jwtTokenService) {
        this.appointmentRepository = appointmentRepository;
        this.userService = userService;
        this.workService = workService;
        this.chatMessageRepository = chatMessageRepository;
        this.notificationService = notificationService;
        this.jwtTokenService = jwtTokenService;
    }

    @Override
    public Mono<Void> updateAppointment(Appointment appointment) {
        return appointmentRepository.save(appointment).then();
    }

    @Override
    @PostAuthorize("returnObject.provider.id == principal.id or returnObject.customer.id == principal.id or hasRole('ADMIN') ")
    public Mono<Appointment> getAppointmentByIdWithAuthorization(int id) {
        return getAppointmentById(id);
    }

    @Override
    public Mono<Appointment> getAppointmentById(int id) {
        return appointmentRepository.findById(id)
                .switchIfEmpty(Mono.error(new AppointmentNotFoundException()));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Flux<Appointment> getAllAppointments() {
        return appointmentRepository.findAll();
    }

    @Override
    public Mono<Void> deleteAppointmentById(int id) {
        return appointmentRepository.deleteById(id);
    }

    @Override
    @PreAuthorize("#customerId == principal.id")
    public Flux<Appointment> getAppointmentByCustomerId(int customerId) {
        return appointmentRepository.findByCustomerId(customerId);
    }

    @Override
    @PreAuthorize("#providerId == principal.id")
    public Flux<Appointment> getAppointmentByProviderId(int providerId) {
        return appointmentRepository.findByProviderId(providerId);
    }

    @Override
    public Flux<Appointment> getAppointmentsByProviderAtDay(int providerId, LocalDate day) {
        return appointmentRepository.findByProviderIdAndStartBetween(providerId, day.atStartOfDay(), day.atStartOfDay().plusDays(1));
    }

    @Override
    public Flux<Appointment> getAppointmentsByCustomerAtDay(int customerId, LocalDate day) {
        return appointmentRepository.findByCustomerIdAndStartBetween(customerId, day.atStartOfDay(), day.atStartOfDay().plusDays(1));
    }

    @Override
    public Flux<TimePeroid> getAvailableHours(int providerId, int customerId, int workId, LocalDate date) {
        Mono<Provider> providerMono = userService.getProviderById(providerId);
        Flux<Appointment> providerAppointments = getAppointmentsByProviderAtDay(providerId, date);
        Flux<Appointment> customerAppointments = getAppointmentsByCustomerAtDay(customerId, date);
        Mono<Work> workMono = workService.getWorkById(workId);

        Mono<List<TimePeroid>> availablePeriodsMono = providerMono.map(provider -> {
            WorkingPlan workingPlan = provider.getWorkingPlan();
            DayPlan selectedDay = workingPlan.getDay(date.getDayOfWeek().toString().toLowerCase());
            return selectedDay.timePeroidsWithBreaksExcluded();
        });

        Flux<TimePeroid> availablePeroidsFlux = availablePeriodsMono.flatMapMany(Flux::fromIterable);

        Flux<TimePeroid> availablePeroidsAfterProviderAppointments = excludeAppointmentsFromTimePeroids(availablePeroidsFlux, providerAppointments);
        Flux<TimePeroid> availablePeroidsAfterCustomerAppointments = excludeAppointmentsFromTimePeroids(availablePeroidsAfterProviderAppointments, customerAppointments);

        return workMono.flatMapMany(work -> calculateAvailableHours(availablePeroidsAfterCustomerAppointments, work));
    }

    @Override
    public Mono<Void> createNewAppointment(int workId, int providerId, int customerId, LocalDateTime start) {
        return isAvailable(workId, providerId, customerId, start)
                .flatMap(available -> {
                    if (available) {
                        Mono<com.example.slabiak.appointmentscheduler.entity.user.customer.Customer> customerMono = userService.getCustomerById(customerId);
                        Mono<Provider> providerMono = userService.getProviderById(providerId);
                        Mono<Work> workMono = workService.getWorkById(workId);

                        return Mono.zip(customerMono, providerMono, workMono)
                                .flatMap(tuple -> {
                                    Appointment appointment = new Appointment();
                                    appointment.setStatus(AppointmentStatus.SCHEDULED);
                                    appointment.setCustomer(tuple.getT1());
                                    appointment.setProvider(tuple.getT2());
                                    Work work = tuple.getT3();
                                    appointment.setWork(work);
                                    appointment.setStart(start);
                                    appointment.setEnd(start.plusMinutes(work.getDuration()));
                                    return appointmentRepository.save(appointment)
                                            .flatMap(savedAppointment -> notificationService.newNewAppointmentScheduledNotification(savedAppointment, true));
                                });
                    } else {
                        return Mono.error(new RuntimeException("Appointment slot not available"));
                    }
                }).then();
    }

    @Override
    public Mono<Void> addMessageToAppointmentChat(int appointmentId, int authorId, ChatMessage chatMessage) {
        return getAppointmentByIdWithAuthorization(appointmentId)
                .flatMap(appointment -> {
                    if (appointment.getProviderId() == authorId || appointment.getCustomerId() == authorId) {
                        return userService.getUserById(authorId)
                                .flatMap(author -> {
                                    chatMessage.setAuthor(author);
                                    chatMessage.setAppointment(appointment);
                                    chatMessage.setCreatedAt(LocalDateTime.now());
                                    return chatMessageRepository.save(chatMessage)
                                            .flatMap(savedMessage -> notificationService.newChatMessageNotification(savedMessage, true));
                                });
                    } else {
                        return Mono.error(new org.springframework.security.access.AccessDeniedException("Unauthorized"));
                    }
                }).then();
    }


    @Override
    public Flux<TimePeroid> calculateAvailableHours(Flux<TimePeroid> availableTimePeroids, Work work) {
        return availableTimePeroids.flatMap(peroid -> {
            List<TimePeroid> availableHours = new ArrayList<>();
            TimePeroid workPeroid = new TimePeroid(peroid.getStart(), peroid.getStart().plusMinutes(work.getDuration()));
            while (workPeroid.getEnd().isBefore(peroid.getEnd()) || workPeroid.getEnd().equals(peroid.getEnd())) {
                availableHours.add(new TimePeroid(workPeroid.getStart(), workPeroid.getStart().plusMinutes(work.getDuration())));
                workPeroid.setStart(workPeroid.getStart().plusMinutes(work.getDuration()));
                workPeroid.setEnd(workPeroid.getEnd().plusMinutes(work.getDuration()));
            }
            return Flux.fromIterable(availableHours);
        });
    }

    @Override
    public Flux<TimePeroid> excludeAppointmentsFromTimePeroids(Flux<TimePeroid> peroids, Flux<Appointment> appointments) {
        return peroids.collectList().zipWith(appointments.collectList())
                .flatMapMany(tuple -> {
                    List<TimePeroid> p = new ArrayList<>(tuple.getT1());
                    List<Appointment> a = tuple.getT2();
                    List<TimePeroid> toAdd = new ArrayList<>();
                    Collections.sort(a);

                    for (Appointment appointment : a) {
                        for (TimePeroid peroid : p) {
                            if ((appointment.getStart().toLocalTime().isBefore(peroid.getStart()) || appointment.getStart().toLocalTime().equals(peroid.getStart())) && appointment.getEnd().toLocalTime().isAfter(peroid.getStart()) && appointment.getEnd().toLocalTime().isBefore(peroid.getEnd())) {
                                peroid.setStart(appointment.getEnd().toLocalTime());
                            }
                            if (appointment.getStart().toLocalTime().isAfter(peroid.getStart()) && appointment.getStart().toLocalTime().isBefore(peroid.getEnd()) && (appointment.getEnd().toLocalTime().isAfter(peroid.getEnd()) || appointment.getEnd().toLocalTime().equals(peroid.getEnd()))) {
                                peroid.setEnd(appointment.getStart().toLocalTime());
                            }
                            if (appointment.getStart().toLocalTime().isAfter(peroid.getStart()) && appointment.getEnd().toLocalTime().isBefore(peroid.getEnd())) {
                                toAdd.add(new TimePeroid(peroid.getStart(), appointment.getStart().toLocalTime()));
                                peroid.setStart(appointment.getEnd().toLocalTime());
                            }
                        }
                    }
                    p.addAll(toAdd);
                    Collections.sort(p);
                    return Flux.fromIterable(p);
                });
    }

    @Override
    public Flux<Appointment> getCanceledAppointmentsByCustomerIdForCurrentMonth(int customerId) {
        return appointmentRepository.findByCustomerIdAndCancelerIdAndCanceledAtAfter(customerId, customerId, LocalDate.now().with(TemporalAdjusters.firstDayOfMonth()).atStartOfDay());
    }


    @Override
    public Mono<Void> updateUserAppointmentsStatuses(int userId) {
        Mono<Void> updateScheduled = appointmentRepository.findScheduledByUserIdWithEndBeforeDate(LocalDateTime.now(), userId)
                .flatMap(appointment -> {
                    appointment.setStatus(AppointmentStatus.FINISHED);
                    return updateAppointment(appointment);
                }).then();

        Mono<Void> updateFinished = appointmentRepository.findFinishedByUserIdWithEndBeforeDate(LocalDateTime.now().minusDays(1), userId)
                .flatMap(appointment -> {
                    appointment.setStatus(AppointmentStatus.INVOICED);
                    return updateAppointment(appointment);
                }).then();

        return updateScheduled.then(updateFinished);
    }

    @Override
    public Mono<Void> updateAllAppointmentsStatuses() {
        Mono<Void> updateScheduled = appointmentRepository.findByStatusAndEndBefore(AppointmentStatus.SCHEDULED, LocalDateTime.now())
                .flatMap(appointment -> {
                    appointment.setStatus(AppointmentStatus.FINISHED);
                    return updateAppointment(appointment)
                            .then(Mono.defer(() -> {
                                if (LocalDateTime.now().minusDays(1).isBefore(appointment.getEnd())) {
                                    return notificationService.newAppointmentFinishedNotification(appointment, true);
                                }
                                return Mono.empty();
                            }));
                }).then();

        Mono<Void> updateFinished = appointmentRepository.findByStatusAndEndBefore(AppointmentStatus.FINISHED, LocalDateTime.now().minusDays(1))
                .flatMap(appointment -> {
                    appointment.setStatus(AppointmentStatus.CONFIRMED);
                    return updateAppointment(appointment);
                }).then();
        return updateScheduled.then(updateFinished);
    }

    @Override
    public Mono<Void> updateAppointmentsStatusesWithExpiredExchangeRequest() {
        return appointmentRepository.findByStatusAndStartBefore(AppointmentStatus.EXCHANGE_REQUESTED, LocalDateTime.now().plusDays(1))
                .flatMap(appointment -> {
                    appointment.setStatus(AppointmentStatus.SCHEDULED);
                    return updateAppointment(appointment);
                }).then();
    }

    @Override
    public Mono<Void> cancelUserAppointmentById(int appointmentId, int userId) {
        return appointmentRepository.findById(appointmentId)
                .flatMap(appointment -> {
                    if (appointment.getCustomerId() == userId || appointment.getProviderId() == userId) {
                        return userService.getUserById(userId)
                                .flatMap(canceler -> {
                                    appointment.setStatus(AppointmentStatus.CANCELED);
                                    appointment.setCanceler(canceler);
                                    appointment.setCanceledAt(LocalDateTime.now());
                                    return appointmentRepository.save(appointment)
                                            .flatMap(savedAppointment -> {
                                                if (canceler.getId() == savedAppointment.getCustomerId()) {
                                                    return notificationService.newAppointmentCanceledByCustomerNotification(savedAppointment, true);
                                                } else if (canceler.getId() == savedAppointment.getProviderId()) {
                                                    return notificationService.newAppointmentCanceledByProviderNotification(savedAppointment, true);
                                                }
                                                return Mono.empty();
                                            });
                                });
                    } else {
                        return Mono.error(new org.springframework.security.access.AccessDeniedException("Unauthorized"));
                    }
                }).then();
    }

    @Override
    public Mono<Boolean> isCustomerAllowedToRejectAppointment(int userId, int appointmentId) {
        Mono<User> userMono = userService.getUserById(userId);
        Mono<Appointment> appointmentMono = getAppointmentByIdWithAuthorization(appointmentId);

        return Mono.zip(userMono, appointmentMono)
                .map(tuple -> {
                    User user = tuple.getT1();
                    Appointment appointment = tuple.getT2();
                    return appointment.getCustomerId() == user.getId() && appointment.getStatus().equals(AppointmentStatus.FINISHED) && !LocalDateTime.now().isAfter(appointment.getEnd().plusDays(1));
                });
    }

    @Override
    public Mono<Boolean> requestAppointmentRejection(int appointmentId, int customerId) {
        return isCustomerAllowedToRejectAppointment(customerId, appointmentId)
                .flatMap(allowed -> {
                    if (allowed) {
                        return getAppointmentByIdWithAuthorization(appointmentId)
                                .flatMap(appointment -> {
                                    appointment.setStatus(AppointmentStatus.REJECTION_REQUESTED);
                                    return notificationService.newAppointmentRejectionRequestedNotification(appointment, true)
                                            .then(updateAppointment(appointment))
                                            .thenReturn(true);
                                });
                    } else {
                        return Mono.just(false);
                    }
                });
    }


    @Override
    public Mono<Boolean> requestAppointmentRejection(String token) {
        return Mono.fromCallable(() -> jwtTokenService.validateToken(token))
                .flatMap(valid -> {
                    if (valid) {
                        int appointmentId = jwtTokenService.getAppointmentIdFromToken(token);
                        int customerId = jwtTokenService.getCustomerIdFromToken(token);
                        return requestAppointmentRejection(appointmentId, customerId);
                    }
                    return Mono.just(false);
                });
    }


    @Override
    public Mono<Boolean> isProviderAllowedToAcceptRejection(int providerId, int appointmentId) {
        Mono<User> userMono = userService.getUserById(providerId);
        Mono<Appointment> appointmentMono = getAppointmentByIdWithAuthorization(appointmentId);

        return Mono.zip(userMono, appointmentMono)
                .map(tuple -> {
                    User user = tuple.getT1();
                    Appointment appointment = tuple.getT2();
                    return appointment.getProviderId() == user.getId() && appointment.getStatus().equals(AppointmentStatus.REJECTION_REQUESTED);
                });
    }

    @Override
    public Mono<Boolean> acceptRejection(int appointmentId, int providerId) {
        return isProviderAllowedToAcceptRejection(providerId, appointmentId)
                .flatMap(allowed -> {
                    if (allowed) {
                        return getAppointmentByIdWithAuthorization(appointmentId)
                                .flatMap(appointment -> {
                                    appointment.setStatus(AppointmentStatus.REJECTED);
                                    return updateAppointment(appointment)
                                            .then(notificationService.newAppointmentRejectionAcceptedNotification(appointment, true))
                                            .thenReturn(true);
                                });
                    } else {
                        return Mono.just(false);
                    }
                });
    }

    @Override
    public Mono<Boolean> acceptRejection(String token) {
        return Mono.fromCallable(() -> jwtTokenService.validateToken(token))
                .flatMap(valid -> {
                    if (valid) {
                        int appointmentId = jwtTokenService.getAppointmentIdFromToken(token);
                        int providerId = jwtTokenService.getProviderIdFromToken(token);
                        return acceptRejection(appointmentId, providerId);
                    }
                    return Mono.just(false);
                });
    }

    @Override
    public Mono<String> getCancelNotAllowedReason(int userId, int appointmentId) {
        Mono<User> userMono = userService.getUserById(userId);
        Mono<Appointment> appointmentMono = getAppointmentByIdWithAuthorization(appointmentId);

        return Mono.zip(userMono, appointmentMono)
                .flatMap(tuple -> {
                    User user = tuple.getT1();
                    Appointment appointment = tuple.getT2();

                    if (user.getRoles().stream().anyMatch(role -> role.getName().equals("ROLE_ADMIN"))) {
                        return Mono.just("Only customer or provider can cancel appointments");
                    }

                    if (appointment.getProviderId() == user.getId()) {
                        if (!appointment.getStatus().equals(AppointmentStatus.SCHEDULED)) {
                            return Mono.just("Only appoinmtents with scheduled status can be cancelled.");
                        } else {
                            return Mono.empty(); // null reason
                        }
                    }

                    if (appointment.getCustomerId() == user.getId()) {
                        if (!appointment.getStatus().equals(AppointmentStatus.SCHEDULED)) {
                            return Mono.just("Only appoinmtents with scheduled status can be cancelled.");
                        } else if (LocalDateTime.now().plusDays(1).isAfter(appointment.getStart())) {
                            return Mono.just("Appointments which will be in less than 24 hours cannot be canceled.");
                        } else {
                            return workService.getWorkById(appointment.getWorkId())
                                    .flatMap(work -> {
                                        if (!work.getEditable()) {
                                            return Mono.just("This type of appointment can be canceled only by Provider.");
                                        }
                                        return getCanceledAppointmentsByCustomerIdForCurrentMonth(userId).count()
                                                .map(count -> {
                                                    if (count >= NUMBER_OF_ALLOWED_CANCELATIONS_PER_MONTH) {
                                                        return "You can't cancel this appointment because you exceeded maximum number of cancellations in this month.";
                                                    } else {
                                                        return null;
                                                    }
                                                });
                                    });
                        }
                    }
                    return Mono.empty(); // null reason
                });
    }


    @Override
    public Mono<Long> getNumberOfCanceledAppointmentsForUser(int userId) {
        return appointmentRepository.findByCancelerId(userId).count();
    }

    @Override
    public Mono<Long> getNumberOfScheduledAppointmentsForUser(int userId) {
        return appointmentRepository.findScheduledByUserId(userId).count();
    }

    @Override
    public Mono<Boolean> isAvailable(int workId, int providerId, int customerId, LocalDateTime start) {
        return workService.isWorkForCustomer(workId, customerId)
                .flatMap(isWorkForCustomer -> {
                    if (!isWorkForCustomer) {
                        return Mono.just(false);
                    }
                    return workService.getWorkById(workId)
                            .flatMap(work -> {
                                TimePeroid timePeroid = new TimePeroid(start.toLocalTime(), start.toLocalTime().plusMinutes(work.getDuration()));
                                return getAvailableHours(providerId, customerId, workId, start.toLocalDate())
                                        .collectList()
                                        .map(availableHours -> availableHours.contains(timePeroid));
                            });
                });
    }

    @Override
    public Flux<Appointment> getConfirmedAppointmentsByCustomerId(int customerId) {
        return appointmentRepository.findByStatusAndCustomerId(AppointmentStatus.CONFIRMED, customerId);
    }
}