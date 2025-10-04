package com.example.slabiak.appointmentscheduler.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.net.URI;

@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
public class WebSecurityConfig {

    private final CustomAuthenticationSuccessHandler customAuthenticationSuccessHandler;

    public WebSecurityConfig(CustomAuthenticationSuccessHandler customAuthenticationSuccessHandler) {
        this.customAuthenticationSuccessHandler = customAuthenticationSuccessHandler;
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/").hasAnyRole("CUSTOMER", "PROVIDER", "ADMIN")
                        .pathMatchers("/api/**").hasAnyRole("CUSTOMER", "PROVIDER", "ADMIN")
                        .pathMatchers("/customers/new/**").permitAll()
                        .pathMatchers("/customers/all").hasRole("ADMIN")
                        .pathMatchers("/providers/new").hasRole("ADMIN")
                        .pathMatchers("/invoices/all").hasRole("ADMIN")
                        .pathMatchers("/providers/all").hasRole("ADMIN")
                        .pathMatchers("/customers/**").hasAnyRole("CUSTOMER", "ADMIN")
                        .pathMatchers("/providers/availability/**").hasRole("PROVIDER")
                        .pathMatchers("/providers/**").hasAnyRole("PROVIDER", "ADMIN")
                        .pathMatchers("/works/**").hasRole("ADMIN")
                        .pathMatchers("/exchange/**").hasRole("CUSTOMER")
                        .pathMatchers("/appointments/new/**").hasRole("CUSTOMER")
                        .pathMatchers("/appointments/**").hasAnyRole("CUSTOMER", "PROVIDER", "ADMIN")
                        .pathMatchers("/invoices/**").hasAnyRole("CUSTOMER", "PROVIDER", "ADMIN")
                        .anyExchange().permitAll()
                )
                .formLogin(formLogin -> formLogin
                        .loginPage("/login")
                        .authenticationSuccessHandler(customAuthenticationSuccessHandler)
                )
                .logout(logout -> logout.logoutUrl("/perform_logout"))
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .accessDeniedHandler((exchange, denied) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.FOUND);
                            exchange.getResponse().getHeaders().setLocation(URI.create("/access-denied"));
                            return exchange.getResponse().setComplete();
                        })
                )
                .build();
    }
}