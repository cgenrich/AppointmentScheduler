package com.example.slabiak.appointmentscheduler.service.appointment;

import com.example.slabiak.appointmentscheduler.entity.Appointment;
import com.example.slabiak.appointmentscheduler.entity.AppointmentStatus;
import com.example.slabiak.appointmentscheduler.service.AppointmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("integration-test")
public class AppointmentServiceIT {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private TransactionalOperator transactionalOperator;

    @Test
    @WithUserDetails("admin")
    public void shouldCreateNewAppointment() {
        Mono<Void> createAppointment = appointmentService.createNewAppointment(1, 2, 3, LocalDateTime.of(2020, 2, 9, 12, 0, 0));

        StepVerifier.create(createAppointment.thenMany(appointmentService.getAllAppointments()).collectList()
                .as(transactionalOperator::transactional))
                .assertNext(allAppointments -> {
                    assertThat(allAppointments).hasSize(2);
                    Appointment newAppointment = allAppointments.stream()
                            .filter(a -> a.getStart().equals(LocalDateTime.of(2020, 2, 9, 12, 0, 0)))
                            .findFirst()
                            .orElseThrow(() -> new AssertionError("Newly created appointment not found"));
                    assertEquals(AppointmentStatus.SCHEDULED, newAppointment.getStatus());
                })
                .verifyComplete();
    }
}