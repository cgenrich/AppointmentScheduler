package com.example.slabiak.appointmentscheduler.service;

import com.example.slabiak.appointmentscheduler.entity.*;
import com.example.slabiak.appointmentscheduler.entity.user.User;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface NotificationService {

    Mono<Void> newNotification(String title, String message, String url, User user);

    Mono<Void> markAsRead(int notificationId, int userId);

    Mono<Void> markAllAsRead(int userId);

    Mono<Notification> getNotificationById(int notificationId);

    Flux<Notification> getAll(int userId);

    Flux<Notification> getUnreadNotifications(int userId);

    Mono<Void> newAppointmentFinishedNotification(Appointment appointment, boolean sendEmail);

    Mono<Void> newAppointmentRejectionRequestedNotification(Appointment appointment, boolean sendEmail);

    Mono<Void> newNewAppointmentScheduledNotification(Appointment appointment, boolean sendEmail);

    Mono<Void> newAppointmentCanceledByCustomerNotification(Appointment appointment, boolean sendEmail);

    Mono<Void> newAppointmentCanceledByProviderNotification(Appointment appointment, boolean sendEmail);

    Mono<Void> newAppointmentRejectionAcceptedNotification(Appointment appointment, boolean sendEmail);

    Mono<Void> newChatMessageNotification(ChatMessage chatMessage, boolean sendEmail);

    Mono<Void> newInvoice(Invoice invoice, boolean sendEmail);

    Mono<Void> newExchangeRequestedNotification(Appointment oldAppointment, Appointment newAppointment, boolean sendEmail);

    Mono<Void> newExchangeAcceptedNotification(ExchangeRequest exchangeRequest, boolean sendEmail);

    Mono<Void> newExchangeRejectedNotification(ExchangeRequest exchangeRequest, boolean sendEmail);
}
