package com.example.slabiak.appointmentscheduler.dao;

import com.example.slabiak.appointmentscheduler.entity.ChatMessage;
import org.springframework.data.r2dbc.repository.R2dbcRepository;

public interface ChatMessageRepository extends R2dbcRepository<ChatMessage, Integer> {

}
