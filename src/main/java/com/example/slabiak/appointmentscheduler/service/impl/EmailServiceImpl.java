package com.example.slabiak.appointmentscheduler.service.impl;

import com.example.slabiak.appointmentscheduler.entity.Appointment;
import com.example.slabiak.appointmentscheduler.entity.ChatMessage;
import com.example.slabiak.appointmentscheduler.entity.ExchangeRequest;
import com.example.slabiak.appointmentscheduler.entity.Invoice;
import com.example.slabiak.appointmentscheduler.entity.user.User;
import com.example.slabiak.appointmentscheduler.service.EmailService;
import com.example.slabiak.appointmentscheduler.service.JwtTokenService;
import com.example.slabiak.appointmentscheduler.util.PdfGeneratorUtil;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.ISpringTemplateEngine;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.File;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender javaMailSender;
    private final ISpringTemplateEngine templateEngine;
    private final JwtTokenService jwtTokenService;
    private final PdfGeneratorUtil pdfGeneratorUtil;
    private final String baseUrl;

    public EmailServiceImpl(JavaMailSender javaMailSender, ISpringTemplateEngine templateEngine, JwtTokenServiceImpl jwtTokenService, PdfGeneratorUtil pdfGeneratorUtil, @Value("${base.url}") String baseUrl) {
        this.javaMailSender = javaMailSender;
        this.templateEngine = templateEngine;
        this.jwtTokenService = jwtTokenService;
        this.pdfGeneratorUtil = pdfGeneratorUtil;
        this.baseUrl = baseUrl;
    }

    @Override
    public Mono<Void> sendEmail(String to, String subject, String templateName, Context templateContext, File attachment) {
        return Mono.fromRunnable(() -> {
            try {
                MimeMessage message = javaMailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message,
                        MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                        StandardCharsets.UTF_8.name());

                String html = templateEngine.process("email/" + templateName, templateContext);

                helper.setTo(to);
                helper.setFrom("appointmentscheduler@gmail.com");
                helper.setSubject(subject);
                helper.setText(html, true);

                if (attachment != null) {
                    helper.addAttachment("invoice", attachment);
                }

                javaMailSender.send(message);

            } catch (MessagingException e) {
                log.error("Error while sending email", e);
            }
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    @Override
    public Mono<Void> sendAppointmentFinishedNotification(Appointment appointment) {
        Context context = new Context();
        context.setVariable("appointment", appointment);
        context.setVariable("url", baseUrl + "/appointments/reject?token=" + jwtTokenService.generateAppointmentRejectionToken(appointment));
        return sendEmail(appointment.getCustomer().getEmail(), "Finished appointment summary", "appointmentFinished", context, null);
    }

    @Override
    public Mono<Void> sendAppointmentRejectionRequestedNotification(Appointment appointment) {
        Context context = new Context();
        context.setVariable("appointment", appointment);
        context.setVariable("url", baseUrl + "/appointments/acceptRejection?token=" + jwtTokenService.generateAcceptRejectionToken(appointment));
        return sendEmail(appointment.getProvider().getEmail(), "Rejection requested", "appointmentRejectionRequested", context, null);
    }

    @Override
    public Mono<Void> sendNewAppointmentScheduledNotification(Appointment appointment) {
        Context context = new Context();
        context.setVariable("appointment", appointment);
        return sendEmail(appointment.getProvider().getEmail(), "New appointment booked", "newAppointmentScheduled", context, null);
    }

    @Override
    public Mono<Void> sendAppointmentCanceledByCustomerNotification(Appointment appointment) {
        Context context = new Context();
        context.setVariable("appointment", appointment);
        context.setVariable("canceler", "customer");
        return sendEmail(appointment.getProvider().getEmail(), "Appointment canceled by Customer", "appointmentCanceled", context, null);
    }

    @Override
    public Mono<Void> sendAppointmentCanceledByProviderNotification(Appointment appointment) {
        Context context = new Context();
        context.setVariable("appointment", appointment);
        context.setVariable("canceler", "provider");
        return sendEmail(appointment.getCustomer().getEmail(), "Appointment canceled by Provider", "appointmentCanceled", context, null);
    }

    @Override
    public Mono<Void> sendInvoice(Invoice invoice) {
        return Mono.fromCallable(() -> {
            Context context = new Context();
            context.setVariable("customer", invoice.getAppointments().get(0).getCustomer().getFirstName() + " " + invoice.getAppointments().get(0).getCustomer().getLastName());
            File invoicePdf = pdfGeneratorUtil.generatePdfFromInvoice(invoice);
            return sendEmail(invoice.getAppointments().get(0).getCustomer().getEmail(), "Appointment invoice", "appointmentInvoice", context, invoicePdf);
        }).flatMap(mono -> mono).subscribeOn(Schedulers.boundedElastic()).then();
    }


    @Override
    public Mono<Void> sendAppointmentRejectionAcceptedNotification(Appointment appointment) {
        Context context = new Context();
        context.setVariable("appointment", appointment);
        return sendEmail(appointment.getCustomer().getEmail(), "Rejection request accepted", "appointmentRejectionAccepted", context, null);
    }

    @Override
    public Mono<Void> sendNewChatMessageNotification(ChatMessage chatMessage) {
        Context context = new Context();
        User recipent = chatMessage.getAuthor().getId() == chatMessage.getAppointment().getProviderId() ? chatMessage.getAppointment().getCustomer() : chatMessage.getAppointment().getProvider();
        context.setVariable("recipent", recipent);
        context.setVariable("appointment", chatMessage.getAppointment());
        context.setVariable("url", baseUrl + "/appointments/" + chatMessage.getAppointment().getId());
        return sendEmail(recipent.getEmail(), "New chat message", "newChatMessage", context, null);
    }

    @Override
    public Mono<Void> sendNewExchangeRequestedNotification(Appointment oldAppointment, Appointment newAppointment) {
        Context context = new Context();
        context.setVariable("oldAppointment", oldAppointment);
        context.setVariable("newAppointment", newAppointment);
        context.setVariable("url", baseUrl + "/appointments/" + newAppointment.getId());
        return sendEmail(newAppointment.getCustomer().getEmail(), "New Appointment Exchange Request", "newExchangeRequest", context, null);
    }

    @Override
    public Mono<Void> sendExchangeRequestAcceptedNotification(ExchangeRequest exchangeRequest) {
        Context context = new Context();
        context.setVariable("exchangeRequest", exchangeRequest);
        context.setVariable("url", baseUrl + "/appointments/" + exchangeRequest.getRequested().getId());
        return sendEmail(exchangeRequest.getRequested().getCustomer().getEmail(), "Exchange request accepted", "exchangeRequestAccepted", context, null);
    }

    @Override
    public Mono<Void> sendExchangeRequestRejectedNotification(ExchangeRequest exchangeRequest) {
        Context context = new Context();
        context.setVariable("exchangeRequest", exchangeRequest);
        context.setVariable("url", baseUrl + "/appointments/" + exchangeRequest.getRequestor().getId());
        return sendEmail(exchangeRequest.getRequestor().getCustomer().getEmail(), "Exchange request rejected", "exchangeRequestRejected", context, null);
    }
}