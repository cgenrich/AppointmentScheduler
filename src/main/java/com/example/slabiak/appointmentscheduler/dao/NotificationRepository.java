package com.example.slabiak.appointmentscheduler.dao;

import com.example.slabiak.appointmentscheduler.entity.Notification;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;


public interface NotificationRepository extends R2dbcRepository<Notification, Integer> {
    Flux<Notification> findByUserIdAndReadFalse(int userId);
}
