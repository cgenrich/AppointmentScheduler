package com.example.slabiak.appointmentscheduler.service.impl;

import com.example.slabiak.appointmentscheduler.dao.NotificationRepository;
import com.example.slabiak.appointmentscheduler.entity.*;
import com.example.slabiak.appointmentscheduler.entity.user.User;
import com.example.slabiak.appointmentscheduler.service.EmailService;
import com.example.slabiak.appointmentscheduler.service.NotificationService;
import com.example.slabiak.appointmentscheduler.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Date;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserService userService;
    private final EmailService emailService;
    private final boolean mailingEnabled;

    public NotificationServiceImpl(@Value("${mailing.enabled}") boolean mailingEnabled, NotificationRepository notificationRepository, UserService userService, EmailService emailService) {
        this.mailingEnabled = mailingEnabled;
        this.notificationRepository = notificationRepository;
        this.userService = userService;
        this.emailService = emailService;
    }

    @Override
    public Mono<Void> newNotification(String title, String message, String url, User user) {
        Notification notification = new Notification();
        notification.setTitle(title);
        notification.setUrl(url);
        notification.setCreatedAt(Date.from(Instant.now()));
        notification.setMessage(message);
        notification.setUserId(user.getId());
        return notificationRepository.save(notification).then();
    }


    @Override
    public Mono<Void> markAsRead(int notificationId, int userId) {
        return notificationRepository.findById(notificationId)
                .flatMap(notification -> {
                    if (notification.getUserId() == userId) {
                        notification.setRead(true);
                        return notificationRepository.save(notification).then();
                    } else {
                        return Mono.error(new org.springframework.security.access.AccessDeniedException("Unauthorized"));
                    }
                });
    }

    @Override
    public Mono<Void> markAllAsRead(int userId) {
        return notificationRepository.findByUserIdAndReadFalse(userId)
                .flatMap(notification -> {
                    notification.setRead(true);
                    return notificationRepository.save(notification);
                }).then();
    }

    @Override
    public Mono<Notification> getNotificationById(int notificationId) {
        return notificationRepository.findById(notificationId);
    }

    @Override
    public Flux<Notification> getAll(int userId) {
        return userService.getUserById(userId)
                .flatMapMany(user -> Flux.fromIterable(user.getNotifications()));
    }

    @Override
    public Flux<Notification> getUnreadNotifications(int userId) {
        return notificationRepository.findByUserIdAndReadFalse(userId);
    }

    @Override
    public Mono<Void> newAppointmentFinishedNotification(Appointment appointment, boolean sendEmail) {
        String title = "Appointment Finished";
        String message = "Appointment finished, you can reject that it took place until " + appointment.getEnd().plusHours(24).toString();
        String url = "/appointments/" + appointment.getId();
        Mono<Void> notificationMono = newNotification(title, message, url, appointment.getCustomer());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendAppointmentFinishedNotification(appointment));
        }
        return notificationMono;
    }

    @Override
    public Mono<Void> newAppointmentRejectionRequestedNotification(Appointment appointment, boolean sendEmail) {
        String title = "Appointment Rejected";
        String message = appointment.getCustomer().getFirstName() + " " + appointment.getCustomer().getLastName() + "rejected an appointment. Your approval is required";
        String url = "/appointments/" + appointment.getId();
        Mono<Void> notificationMono = newNotification(title, message, url, appointment.getProvider());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendAppointmentRejectionRequestedNotification(appointment));
        }
        return notificationMono;
    }

    @Override
    public Mono<Void> newNewAppointmentScheduledNotification(Appointment appointment, boolean sendEmail) {
        String title = "New appointment scheduled";
        String message = "New appointment scheduled with" + appointment.getCustomer().getFirstName() + " " + appointment.getProvider().getLastName() + " on " + appointment.getStart().toString();
        String url = "/appointments/" + appointment.getId();
        Mono<Void> notificationMono = newNotification(title, message, url, appointment.getProvider());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendNewAppointmentScheduledNotification(appointment));
        }
        return notificationMono;
    }

    @Override
    public Mono<Void> newAppointmentCanceledByCustomerNotification(Appointment appointment, boolean sendEmail) {
        String title = "Appointment Canceled";
        String message = appointment.getCustomer().getFirstName() + " " + appointment.getCustomer().getLastName() + " cancelled appointment scheduled at " + appointment.getStart().toString();
        String url = "/appointments/" + appointment.getId();
        Mono<Void> notificationMono = newNotification(title, message, url, appointment.getProvider());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendAppointmentCanceledByCustomerNotification(appointment));
        }
        return notificationMono;
    }

    @Override
    public Mono<Void> newAppointmentCanceledByProviderNotification(Appointment appointment, boolean sendEmail) {
        String title = "Appointment Canceled";
        String message = appointment.getProvider().getFirstName() + " " + appointment.getProvider().getLastName() + " cancelled appointment scheduled at " + appointment.getStart().toString();
        String url = "/appointments/" + appointment.getId();
        Mono<Void> notificationMono = newNotification(title, message, url, appointment.getCustomer());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendAppointmentCanceledByProviderNotification(appointment));
        }
        return notificationMono;
    }

    public Mono<Void> newInvoice(Invoice invoice, boolean sendEmail) {
        String title = "New invoice";
        String message = "New invoice has been issued for you";
        String url = "/invoices/" + invoice.getId();
        Mono<Void> notificationMono = newNotification(title, message, url, invoice.getAppointments().get(0).getCustomer());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendInvoice(invoice));
        }
        return notificationMono;
    }

    @Override
    public Mono<Void> newExchangeRequestedNotification(Appointment oldAppointment, Appointment newAppointment, boolean sendEmail) {
        String title = "Request for exchange";
        String message = "One of the users sent you a request to exchange his appointment with your appointment";
        String url = "/appointments/" + newAppointment.getId();
        Mono<Void> notificationMono = newNotification(title, message, url, newAppointment.getCustomer());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendNewExchangeRequestedNotification(oldAppointment, newAppointment));
        }
        return notificationMono;
    }

    @Override
    public Mono<Void> newExchangeAcceptedNotification(ExchangeRequest exchangeRequest, boolean sendEmail) {
        String title = "Exchange request accepted";
        String message = "Someone accepted your appointment exchange request from " + exchangeRequest.getRequested().getStart() + " to " + exchangeRequest.getRequestor().getStart();
        String url = "/appointments/" + exchangeRequest.getRequested().getId();
        Mono<Void> notificationMono = newNotification(title, message, url, exchangeRequest.getRequested().getCustomer());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendExchangeRequestAcceptedNotification(exchangeRequest));
        }
        return notificationMono;
    }

    @Override
    public Mono<Void> newExchangeRejectedNotification(ExchangeRequest exchangeRequest, boolean sendEmail) {
        String title = "Exchange request rejected";
        String message = "Someone rejected your appointment exchange request from " + exchangeRequest.getRequestor().getStart() + " to " + exchangeRequest.getRequested().getStart();
        String url = "/appointments/" + exchangeRequest.getRequestor().getId();
        Mono<Void> notificationMono = newNotification(title, message, url, exchangeRequest.getRequestor().getCustomer());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendExchangeRequestRejectedNotification(exchangeRequest));
        }
        return notificationMono;
    }

    @Override
    public Mono<Void> newAppointmentRejectionAcceptedNotification(Appointment appointment, boolean sendEmail) {
        String title = "Rejection accepted";
        String message = "You provider accepted your rejection request";
        String url = "/appointments/" + appointment.getId();
        Mono<Void> notificationMono = newNotification(title, message, url, appointment.getCustomer());
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendAppointmentRejectionAcceptedNotification(appointment));
        }
        return notificationMono;
    }

    @Override
    public Mono<Void> newChatMessageNotification(ChatMessage chatMessage, boolean sendEmail) {
        String title = "New chat message";
        String message = "You have new chat message from " + chatMessage.getAuthor().getFirstName() + " regarding appointment scheduled at " + chatMessage.getAppointment().getStart();
        String url = "/appointments/" + chatMessage.getAppointment().getId();
        User recipient = chatMessage.getAuthor().getId() == chatMessage.getAppointment().getProviderId() ? chatMessage.getAppointment().getCustomer() : chatMessage.getAppointment().getProvider();
        Mono<Void> notificationMono = newNotification(title, message, url, recipient);
        if (sendEmail && mailingEnabled) {
            return notificationMono.then(emailService.sendNewChatMessageNotification(chatMessage));
        }
        return notificationMono;
    }

}