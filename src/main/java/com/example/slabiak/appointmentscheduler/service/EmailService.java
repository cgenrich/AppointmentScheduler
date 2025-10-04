package com.example.slabiak.appointmentscheduler.service;

import com.example.slabiak.appointmentscheduler.entity.Appointment;
import com.example.slabiak.appointmentscheduler.entity.ChatMessage;
import com.example.slabiak.appointmentscheduler.entity.ExchangeRequest;
import com.example.slabiak.appointmentscheduler.entity.Invoice;
import org.thymeleaf.context.Context;
import reactor.core.publisher.Mono;

import java.io.File;

public interface EmailService {
    Mono<Void> sendEmail(String to, String subject, String templateName, Context templateContext, File attachment);

    Mono<Void> sendAppointmentFinishedNotification(Appointment appointment);

    Mono<Void> sendAppointmentRejectionRequestedNotification(Appointment appointment);

    Mono<Void> sendNewAppointmentScheduledNotification(Appointment appointment);

    Mono<Void> sendAppointmentCanceledByCustomerNotification(Appointment appointment);

    Mono<Void> sendAppointmentCanceledByProviderNotification(Appointment appointment);

    Mono<Void> sendInvoice(Invoice invoice);

    Mono<Void> sendAppointmentRejectionAcceptedNotification(Appointment appointment);

    Mono<Void> sendNewChatMessageNotification(ChatMessage appointment);

    Mono<Void> sendNewExchangeRequestedNotification(Appointment oldAppointment, Appointment newAppointment);

    Mono<Void> sendExchangeRequestAcceptedNotification(ExchangeRequest exchangeRequest);

    Mono<Void> sendExchangeRequestRejectedNotification(ExchangeRequest exchangeRequest);
}
