package com.example.slabiak.appointmentscheduler.dao;

import com.example.slabiak.appointmentscheduler.entity.Appointment;
import com.example.slabiak.appointmentscheduler.entity.AppointmentStatus;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;

public interface AppointmentRepository extends R2dbcRepository<Appointment, Integer> {

    Flux<Appointment> findByCustomerId(int customerId);

    Flux<Appointment> findByProviderId(int providerId);

    Flux<Appointment> findByCancelerId(int userId);

    @Query("select * from appointments where status='SCHEDULED' and (customer_id = :userId or provider_id = :userId)")
    Flux<Appointment> findScheduledByUserId(@Param("userId") int userId);

    Flux<Appointment> findByProviderIdAndStartBetween(int providerId, LocalDateTime startPeroid, LocalDateTime endPeroid);

    Flux<Appointment> findByCustomerIdAndStartBetween(int customerId, LocalDateTime startPeroid, LocalDateTime endPeroid);

    Flux<Appointment> findByCustomerIdAndCancelerIdAndCanceledAtAfter(int customerId, int cancelerId, LocalDateTime date);

    Flux<Appointment> findByStatusAndEndBefore(AppointmentStatus status, LocalDateTime now);

    @Query("select * from appointments where status = 'SCHEDULED' and :date >= end and (customer_id = :userId or provider_id = :userId)")
    Flux<Appointment> findScheduledByUserIdWithEndBeforeDate(@Param("date") LocalDateTime date, @Param("userId") int userId);

    @Query("select * from appointments where status = 'FINISHED' and :date >= end")
    Flux<Appointment> findFinishedWithEndBeforeDate(@Param("date") LocalDateTime date);

    @Query("select * from appointments where status = 'FINISHED' and :date >= end and (customer_id = :userId or provider_id = :userId)")
    Flux<Appointment> findFinishedByUserIdWithEndBeforeDate(@Param("date") LocalDateTime date, @Param("userId") int userId);

    Flux<Appointment> findByStatusAndCustomerId(AppointmentStatus status, int customerId);

    @Query("select a.* from appointments a inner join works w on a.work_id = w.id where a.status = 'SCHEDULED' and a.customer_id <> :customerId and a.provider_id= :providerId and a.start >= :start and w.id = :workId")
    Flux<Appointment> getEligibleAppointmentsForExchange(@Param("start") LocalDateTime start, @Param("customerId") Integer customerId, @Param("providerId") Integer providerId, @Param("workId") Integer workId);

    Flux<Appointment> findByStatusAndStartBefore(AppointmentStatus status, LocalDateTime date);

}
