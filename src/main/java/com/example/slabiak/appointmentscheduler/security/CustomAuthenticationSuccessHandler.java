package com.example.slabiak.appointmentscheduler.security;

import com.example.slabiak.appointmentscheduler.service.AppointmentService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.server.WebFilterExchange;
import org.springframework.security.web.server.authentication.ServerAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;

@Component
public class CustomAuthenticationSuccessHandler implements ServerAuthenticationSuccessHandler {

    private final AppointmentService appointmentService;

    public CustomAuthenticationSuccessHandler(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @Override
    public Mono<Void> onAuthenticationSuccess(WebFilterExchange webFilterExchange, Authentication authentication) {
        CustomUserDetails currentUser = (CustomUserDetails) authentication.getPrincipal();
        ServerWebExchange exchange = webFilterExchange.getExchange();

        Mono<Void> updateStatusMono;
        if (currentUser.hasRole("ROLE_ADMIN")) {
            updateStatusMono = appointmentService.updateAllAppointmentsStatuses();
        } else {
            updateStatusMono = appointmentService.updateUserAppointmentsStatuses(currentUser.getId());
        }

        return updateStatusMono.then(Mono.defer(() -> {
            exchange.getResponse().setStatusCode(HttpStatus.FOUND);
            exchange.getResponse().getHeaders().setLocation(URI.create("/"));
            return exchange.getResponse().setComplete();
        }));
    }
}