package com.example.slabiak.appointmentscheduler.dao;

import com.example.slabiak.appointmentscheduler.entity.ExchangeRequest;
import org.springframework.data.r2dbc.repository.R2dbcRepository;

public interface ExchangeRequestRepository extends R2dbcRepository<ExchangeRequest, Integer> {
}
