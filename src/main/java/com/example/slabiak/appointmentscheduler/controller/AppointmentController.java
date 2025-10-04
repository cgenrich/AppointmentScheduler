package com.example.slabiak.appointmentscheduler.controller;

import com.example.slabiak.appointmentscheduler.entity.Appointment;
import com.example.slabiak.appointmentscheduler.entity.ChatMessage;
import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import com.example.slabiak.appointmentscheduler.service.AppointmentService;
import com.example.slabiak.appointmentscheduler.service.ExchangeService;
import com.example.slabiak.appointmentscheduler.service.UserService;
import com.example.slabiak.appointmentscheduler.service.WorkService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/appointments")
public class AppointmentController {

    private static final String REJECTION_CONFIRMATION_VIEW = "appointments/rejectionConfirmation";

    private final WorkService workService;
    private final UserService userService;
    private final AppointmentService appointmentService;
    private final ExchangeService exchangeService;

    public AppointmentController(WorkService workService, UserService userService, AppointmentService appointmentService, ExchangeService exchangeService) {
        this.workService = workService;
        this.userService = userService;
        this.appointmentService = appointmentService;
        this.exchangeService = exchangeService;
    }

    @GetMapping("/all")
    public Mono<String> showAllAppointments(Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        String appointmentsModelName = "appointments";

        if (currentUser.hasRole("ROLE_CUSTOMER")) {
            model.addAttribute(appointmentsModelName, appointmentService.getAppointmentByCustomerId(currentUser.getId()));
        } else if (currentUser.hasRole("ROLE_PROVIDER")) {
            model.addAttribute(appointmentsModelName, appointmentService.getAppointmentByProviderId(currentUser.getId()));
        } else if (currentUser.hasRole("ROLE_ADMIN")) {
            model.addAttribute(appointmentsModelName, appointmentService.getAllAppointments());
        }
        return Mono.just("appointments/listAppointments");
    }

    @GetMapping("/{id}")
    public Mono<String> showAppointmentDetail(@PathVariable("id") int appointmentId, Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        Mono<Appointment> appointmentMono = appointmentService.getAppointmentByIdWithAuthorization(appointmentId);
        Mono<Boolean> allowedToRequestRejectionMono = appointmentService.isCustomerAllowedToRejectAppointment(currentUser.getId(), appointmentId);
        Mono<Boolean> allowedToAcceptRejectionMono = appointmentService.isProviderAllowedToAcceptRejection(currentUser.getId(), appointmentId);
        Mono<Boolean> allowedToExchangeMono = exchangeService.checkIfEligibleForExchange(currentUser.getId(), appointmentId);
        Mono<String> cancelNotAllowedReasonMono = appointmentService.getCancelNotAllowedReason(currentUser.getId(), appointmentId);

        return Mono.zip(appointmentMono, allowedToRequestRejectionMono, allowedToAcceptRejectionMono, allowedToExchangeMono, cancelNotAllowedReasonMono)
                .flatMap(tuple -> {
                    Appointment appointment = tuple.getT1();
                    boolean allowedToRequestRejection = tuple.getT2();
                    String cancelNotAllowedReason = tuple.getT5();

                    model.addAttribute("appointment", appointment);
                    model.addAttribute("chatMessage", new ChatMessage());
                    model.addAttribute("allowedToRequestRejection", allowedToRequestRejection);
                    model.addAttribute("allowedToAcceptRejection", tuple.getT3());
                    model.addAttribute("allowedToExchange", tuple.getT4());

                    if (allowedToRequestRejection) {
                        model.addAttribute("remainingTime", formatDuration(Duration.between(LocalDateTime.now(), appointment.getEnd().plusDays(1))));
                    }

                    model.addAttribute("allowedToCancel", cancelNotAllowedReason == null);
                    model.addAttribute("cancelNotAllowedReason", cancelNotAllowedReason);

                    return Mono.just("appointments/appointmentDetail");
                });
    }


    @PostMapping("/reject")
    public Mono<String> processAppointmentRejectionRequest(@RequestParam("appointmentId") int appointmentId, @AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        return appointmentService.requestAppointmentRejection(appointmentId, currentUser.getId())
                .flatMap(result -> {
                    model.addAttribute("result", result);
                    model.addAttribute("type", "request");
                    return Mono.just(REJECTION_CONFIRMATION_VIEW);
                });
    }

    @GetMapping("/reject")
    public Mono<String> processAppointmentRejectionRequest(@RequestParam("token") String token, Model model) {
        return appointmentService.requestAppointmentRejection(token)
                .flatMap(result -> {
                    model.addAttribute("result", result);
                    model.addAttribute("type", "request");
                    return Mono.just(REJECTION_CONFIRMATION_VIEW);
                });
    }

    @PostMapping("/acceptRejection")
    public Mono<String> acceptAppointmentRejectionRequest(@RequestParam("appointmentId") int appointmentId, @AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        return appointmentService.acceptRejection(appointmentId, currentUser.getId())
                .flatMap(result -> {
                    model.addAttribute("result", result);
                    model.addAttribute("type", "accept");
                    return Mono.just(REJECTION_CONFIRMATION_VIEW);
                });
    }

    @GetMapping("/acceptRejection")
    public Mono<String> acceptAppointmentRejectionRequest(@RequestParam("token") String token, Model model) {
        return appointmentService.acceptRejection(token)
                .flatMap(result -> {
                    model.addAttribute("result", result);
                    model.addAttribute("type", "accept");
                    return Mono.just(REJECTION_CONFIRMATION_VIEW);
                });
    }

    @PostMapping("/messages/new")
    public Mono<String> addNewChatMessage(@ModelAttribute("chatMessage") ChatMessage chatMessage, @RequestParam("appointmentId") int appointmentId, @AuthenticationPrincipal CustomUserDetails currentUser) {
        int authorId = currentUser.getId();
        return appointmentService.addMessageToAppointmentChat(appointmentId, authorId, chatMessage)
                .then(Mono.just("redirect:/appointments/" + appointmentId));
    }

    @GetMapping("/new")
    public Mono<String> selectProvider(Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        if (currentUser.hasRole("ROLE_CUSTOMER_RETAIL")) {
            model.addAttribute("providers", userService.getProvidersWithRetailWorks());
        } else if (currentUser.hasRole("ROLE_CUSTOMER_CORPORATE")) {
            model.addAttribute("providers", userService.getProvidersWithCorporateWorks());
        }
        return Mono.just("appointments/selectProvider");
    }

    @GetMapping("/new/{providerId}")
    public Mono<String> selectService(@PathVariable("providerId") int providerId, Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        if (currentUser.hasRole("ROLE_CUSTOMER_RETAIL")) {
            model.addAttribute("works", workService.getWorksForRetailCustomerByProviderId(providerId));
        } else if (currentUser.hasRole("ROLE_CUSTOMER_CORPORATE")) {
            model.addAttribute("works", workService.getWorksForCorporateCustomerByProviderId(providerId));
        }
        model.addAttribute("providerId", providerId);
        return Mono.just("appointments/selectService");
    }

    @GetMapping("/new/{providerId}/{workId}")
    public Mono<String> selectDate(@PathVariable("workId") int workId, @PathVariable("providerId") int providerId, Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return workService.isWorkForCustomer(workId, currentUser.getId())
                .flatMap(isWorkForCustomer -> {
                    if (isWorkForCustomer) {
                        model.addAttribute("providerId", providerId);
                        model.addAttribute("workId", workId);
                        return Mono.just("appointments/selectDate");
                    } else {
                        return Mono.just("redirect:/appointments/new");
                    }
                });
    }

    @GetMapping("/new/{providerId}/{workId}/{dateTime}")
    public Mono<String> showNewAppointmentSummary(@PathVariable("workId") int workId, @PathVariable("providerId") int providerId, @PathVariable("dateTime") String start, Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        LocalDateTime startTime = LocalDateTime.parse(start);
        return appointmentService.isAvailable(workId, providerId, currentUser.getId(), startTime)
                .flatMap(isAvailable -> {
                    if (isAvailable) {
                        Mono<String> providerNameMono = userService.getProviderById(providerId)
                                .map(provider -> provider.getFirstName() + " " + provider.getLastName());
                        Mono<com.example.slabiak.appointmentscheduler.entity.Work> workMono = workService.getWorkById(workId);

                        return Mono.zip(providerNameMono, workMono)
                                .flatMap(tuple -> {
                                    model.addAttribute("work", tuple.getT2());
                                    model.addAttribute("provider", tuple.getT1());
                                    model.addAttribute("providerId", providerId);
                                    model.addAttribute("start", startTime);
                                    model.addAttribute("end", startTime.plusMinutes(tuple.getT2().getDuration()));
                                    return Mono.just("appointments/newAppointmentSummary");
                                });
                    } else {
                        return Mono.just("redirect:/appointments/new");
                    }
                });
    }

    @PostMapping("/new")
    public Mono<String> bookAppointment(@RequestParam("workId") int workId, @RequestParam("providerId") int providerId, @RequestParam("start") String start, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return appointmentService.createNewAppointment(workId, providerId, currentUser.getId(), LocalDateTime.parse(start))
                .then(Mono.just("redirect:/appointments/all"));
    }

    @PostMapping("/cancel")
    public Mono<String> cancelAppointment(@RequestParam("appointmentId") int appointmentId, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return appointmentService.cancelUserAppointmentById(appointmentId, currentUser.getId())
                .then(Mono.just("redirect:/appointments/all"));
    }


    public static String formatDuration(Duration duration) {
        long s = duration.getSeconds();
        return String.format("%dh%02dm", s / 3600, (s % 3600) / 60);
    }

}