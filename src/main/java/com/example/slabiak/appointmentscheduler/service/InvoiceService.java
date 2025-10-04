package com.example.slabiak.appointmentscheduler.service;

import com.example.slabiak.appointmentscheduler.entity.Invoice;
import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.File;

public interface InvoiceService {
    Mono<Void> createNewInvoice(Invoice invoice);

    Mono<Invoice> getInvoiceByAppointmentId(int appointmentId);

    Mono<Invoice> getInvoiceById(int invoiceId);

    Flux<Invoice> getAllInvoices();

    Mono<Void> changeInvoiceStatusToPaid(int invoiceId);

    Mono<Void> issueInvoicesForConfirmedAppointments();

    Mono<String> generateInvoiceNumber();

    Mono<File> generatePdfForInvoice(int invoiceId);

    Mono<Boolean> isUserAllowedToDownloadInvoice(CustomUserDetails user, Invoice invoice);
}

