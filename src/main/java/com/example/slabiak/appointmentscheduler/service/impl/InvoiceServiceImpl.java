package com.example.slabiak.appointmentscheduler.service.impl;

import com.example.slabiak.appointmentscheduler.dao.InvoiceRepository;
import com.example.slabiak.appointmentscheduler.entity.Appointment;
import com.example.slabiak.appointmentscheduler.entity.AppointmentStatus;
import com.example.slabiak.appointmentscheduler.entity.Invoice;
import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import com.example.slabiak.appointmentscheduler.service.AppointmentService;
import com.example.slabiak.appointmentscheduler.service.InvoiceService;
import com.example.slabiak.appointmentscheduler.service.NotificationService;
import com.example.slabiak.appointmentscheduler.service.UserService;
import com.example.slabiak.appointmentscheduler.util.PdfGeneratorUtil;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final PdfGeneratorUtil pdfGeneratorUtil;
    private final UserService userService;
    private final AppointmentService appointmentService;
    private final NotificationService notificationService;
    private final TransactionalOperator transactionalOperator;

    public InvoiceServiceImpl(InvoiceRepository invoiceRepository, PdfGeneratorUtil pdfGeneratorUtil, UserService userService, AppointmentService appointmentService, NotificationService notificationService, TransactionalOperator transactionalOperator) {
        this.invoiceRepository = invoiceRepository;
        this.pdfGeneratorUtil = pdfGeneratorUtil;
        this.userService = userService;
        this.appointmentService = appointmentService;
        this.notificationService = notificationService;
        this.transactionalOperator = transactionalOperator;
    }

    @Override
    public Mono<String> generateInvoiceNumber() {
        return invoiceRepository.findByIssuedAfter(LocalDate.now().with(TemporalAdjusters.firstDayOfMonth()).atStartOfDay())
                .count()
                .map(count -> {
                    long nextInvoiceNumber = count + 1;
                    LocalDateTime today = LocalDateTime.now();
                    return "FV/" + today.getYear() + "/" + today.getMonthValue() + "/" + nextInvoiceNumber;
                });
    }

    @Override
    public Mono<Void> createNewInvoice(Invoice invoice) {
        return invoiceRepository.save(invoice).then();
    }

    @Override
    public Mono<Invoice> getInvoiceByAppointmentId(int appointmentId) {
        return invoiceRepository.findByAppointmentId(appointmentId);
    }

    @Override
    public Mono<Invoice> getInvoiceById(int invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .switchIfEmpty(Mono.error(new RuntimeException("Invoice not found")));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Flux<Invoice> getAllInvoices() {
        return invoiceRepository.findAll();
    }

    @Override
    public Mono<File> generatePdfForInvoice(int invoiceId) {
        Mono<CustomUserDetails> currentUserMono = ReactiveSecurityContextHolder.getContext()
                .map(ctx -> (CustomUserDetails) ctx.getAuthentication().getPrincipal());

        return currentUserMono.zipWith(getInvoiceById(invoiceId))
                .flatMap(tuple -> {
                    CustomUserDetails user = tuple.getT1();
                    Invoice invoice = tuple.getT2();
                    return isUserAllowedToDownloadInvoice(user, invoice)
                            .flatMap(isAllowed -> {
                                if (!isAllowed) {
                                    return Mono.error(new org.springframework.security.access.AccessDeniedException("Unauthorized"));
                                }
                                return Mono.fromCallable(() -> pdfGeneratorUtil.generatePdfFromInvoice(invoice))
                                        .subscribeOn(Schedulers.boundedElastic());
                            });
                });
    }

    @Override
    public Mono<Boolean> isUserAllowedToDownloadInvoice(CustomUserDetails user, Invoice invoice) {
        if (user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return Mono.just(true);
        }
        return Flux.fromIterable(invoice.getAppointments())
                .any(a -> a.getProviderId() == user.getId() || a.getCustomerId() == user.getId());
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Mono<Void> changeInvoiceStatusToPaid(int invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .flatMap(invoice -> {
                    invoice.setStatus("paid");
                    return invoiceRepository.save(invoice);
                })
                .then();
    }

    @Override
    public Mono<Void> issueInvoicesForConfirmedAppointments() {
        return userService.getAllCustomers()
                .flatMap(customer -> {
                    Mono<List<Appointment>> appointmentsToIssueInvoiceMono = appointmentService.getConfirmedAppointmentsByCustomerId(customer.getId())
                            .collectList();

                    return appointmentsToIssueInvoiceMono
                            .filter(appointments -> !appointments.isEmpty())
                            .flatMap(appointments -> {
                                Mono<Void> updateAppointments = Flux.fromIterable(appointments)
                                        .flatMap(appointment -> {
                                            appointment.setStatus(AppointmentStatus.INVOICED);
                                            return appointmentService.updateAppointment(appointment);
                                        }).then();

                                Mono<Invoice> createInvoice = generateInvoiceNumber()
                                        .map(invoiceNumber -> new Invoice(invoiceNumber, "issued", LocalDateTime.now(), appointments));

                                return createInvoice
                                        .flatMap(invoiceRepository::save)
                                        .flatMap(savedInvoice -> notificationService.newInvoice(savedInvoice, true))
                                        .then(updateAppointments);

                            });
                })
                .as(transactionalOperator::transactional)
                .then();
    }
}