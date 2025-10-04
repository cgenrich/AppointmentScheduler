package com.example.slabiak.appointmentscheduler.dao;

import com.example.slabiak.appointmentscheduler.entity.Invoice;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

public interface InvoiceRepository extends R2dbcRepository<Invoice, Integer> {

    Flux<Invoice> findByIssuedAfter(LocalDateTime beginingOfCurrentMonth);

    @Query("select i.* from invoices i inner join appointments a on i.id = a.invoice_id where a.id = :appointmentId")
    Mono<Invoice> findByAppointmentId(@Param("appointmentId") int appointmentId);
}
