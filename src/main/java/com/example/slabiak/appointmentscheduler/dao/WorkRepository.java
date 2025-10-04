package com.example.slabiak.appointmentscheduler.dao;

import com.example.slabiak.appointmentscheduler.entity.Work;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Flux;


public interface WorkRepository extends R2dbcRepository<Work, Integer> {
    @Query("select w.* from works w inner join work_provider wp on w.id = wp.work_id where wp.provider_id = :providerId")
    Flux<Work> findByProviderId(@Param("providerId") int providerId);

    Flux<Work> findByTargetCustomer(String targetCustomer);

    @Query("select w.* from works w inner join work_provider wp on w.id = wp.work_id where wp.provider_id = :providerId and w.target_customer = :target")
    Flux<Work> findByTargetCustomerAndProviderId(@Param("target") String targetCustomer, @Param("providerId") int providerId);
}
