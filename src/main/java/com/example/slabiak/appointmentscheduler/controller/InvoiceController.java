package com.example.slabiak.appointmentscheduler.controller;

import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import com.example.slabiak.appointmentscheduler.service.InvoiceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import reactor.core.publisher.Mono;

@Slf4j
@Controller
@RequestMapping("/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/all")
    public Mono<String> showAllInvoices(Model model) {
        model.addAttribute("invoices", invoiceService.getAllInvoices());
        return Mono.just("invoices/listInvoices");
    }

    @PostMapping("/paid/{invoiceId}")
    public Mono<String> changeStatusToPaid(@PathVariable("invoiceId") int invoiceId) {
        return invoiceService.changeInvoiceStatusToPaid(invoiceId)
                .then(Mono.just("redirect:/invoices/all"));
    }

    @GetMapping("/issue")
    public Mono<String> issueInvoicesManually() {
        return invoiceService.issueInvoicesForConfirmedAppointments()
                .then(Mono.just("redirect:/invoices/all"));
    }

    @GetMapping("/download/{invoiceId}")
    public Mono<ResponseEntity<Resource>> downloadInvoice(@PathVariable("invoiceId") int invoiceId, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return invoiceService.generatePdfForInvoice(invoiceId)
                .map(invoicePdf -> {
                    try {
                        HttpHeaders respHeaders = new HttpHeaders();
                        respHeaders.setContentType(MediaType.APPLICATION_PDF);
                        respHeaders.setContentLength(invoicePdf.length());
                        respHeaders.setContentDispositionFormData("attachment", invoicePdf.getName());
                        Resource resource = new FileSystemResource(invoicePdf);
                        return new ResponseEntity<>(resource, respHeaders, HttpStatus.OK);
                    } catch (Exception e) {
                        log.error("Error while generating pdf for download, error: {} ", e.getLocalizedMessage());
                        return new ResponseEntity<Resource>(HttpStatus.INTERNAL_SERVER_ERROR);
                    }
                })
                .onErrorResume(e -> {
                    log.error("Error while generating pdf for download, error: {} ", e.getLocalizedMessage());
                    return Mono.just(new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR));
                });
    }
}