package com.example.slabiak.appointmentscheduler.controller;

import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import com.example.slabiak.appointmentscheduler.service.AppointmentService;
import com.example.slabiak.appointmentscheduler.service.ExchangeService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/exchange")
public class ExchangeController {

    private final ExchangeService exchangeService;
    private final AppointmentService appointmentService;

    public ExchangeController(ExchangeService exchangeService, AppointmentService appointmentService) {
        this.exchangeService = exchangeService;
        this.appointmentService = appointmentService;
    }

    @GetMapping("/{oldAppointmentId}")
    public Mono<String> showEligibleAppointmentsToExchange(@PathVariable("oldAppointmentId") int oldAppointmentId, Model model) {
        return exchangeService.getEligibleAppointmentsForExchange(oldAppointmentId)
                .collectList()
                .map(eligibleAppointments -> {
                    model.addAttribute("appointmentId", oldAppointmentId);
                    model.addAttribute("numberOfEligibleAppointments", eligibleAppointments.size());
                    model.addAttribute("eligibleAppointments", eligibleAppointments);
                    return "exchange/listProposals";
                });
    }

    @GetMapping("/{oldAppointmentId}/{newAppointmentId}")
    public Mono<String> showExchangeSummaryScreen(@PathVariable("oldAppointmentId") int oldAppointmentId, @PathVariable("newAppointmentId") int newAppointmentId, Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return exchangeService.checkIfExchangeIsPossible(oldAppointmentId, newAppointmentId, currentUser.getId())
                .flatMap(isPossible -> {
                    if (isPossible) {
                        Mono<com.example.slabiak.appointmentscheduler.entity.Appointment> oldAppointmentMono = appointmentService.getAppointmentByIdWithAuthorization(oldAppointmentId);
                        Mono<com.example.slabiak.appointmentscheduler.entity.Appointment> newAppointmentMono = appointmentService.getAppointmentById(newAppointmentId);
                        return Mono.zip(oldAppointmentMono, newAppointmentMono)
                                .map(tuple -> {
                                    model.addAttribute("oldAppointment", tuple.getT1());
                                    model.addAttribute("newAppointment", tuple.getT2());
                                    return "exchange/exchangeSummary";
                                });
                    } else {
                        return Mono.just("redirect:/appointments/all");
                    }
                });
    }

    @PostMapping()
    public Mono<String> processExchangeRequest(@RequestParam("oldAppointmentId") int oldAppointmentId, @RequestParam("newAppointmentId") int newAppointmentId, Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return exchangeService.requestExchange(oldAppointmentId, newAppointmentId, currentUser.getId())
                .map(result -> {
                    if (result) {
                        model.addAttribute("message", "Exchange request successfully sent!");
                    } else {
                        model.addAttribute("message", "Error! Exchange not sent!");
                    }
                    return "exchange/requestConfirmation";
                });
    }

    @PostMapping("/accept")
    public Mono<String> processExchangeAcceptation(@RequestParam("exchangeId") int exchangeId, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return exchangeService.acceptExchange(exchangeId, currentUser.getId())
                .then(Mono.just("redirect:/appointments/all"));
    }

    @PostMapping("/reject")
    public Mono<String> processExchangeRejection(@RequestParam("exchangeId") int exchangeId, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return exchangeService.rejectExchange(exchangeId, currentUser.getId())
                .then(Mono.just("redirect:/appointments/all"));
    }
}