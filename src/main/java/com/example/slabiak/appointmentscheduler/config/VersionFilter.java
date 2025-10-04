package com.example.slabiak.appointmentscheduler.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
public class VersionFilter implements WebFilter {

    @Autowired
    private BuildProperties buildProperties;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (buildProperties != null) {
            exchange.getAttributes().put("version", buildProperties.getVersion());
        }
        return chain.filter(exchange);
    }
}