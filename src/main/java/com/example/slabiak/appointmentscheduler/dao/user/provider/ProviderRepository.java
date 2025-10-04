package com.example.slabiak.appointmentscheduler.dao.user.provider;

import com.example.slabiak.appointmentscheduler.dao.user.CommonUserRepository;
import com.example.slabiak.appointmentscheduler.entity.user.provider.Provider;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Flux;

public interface ProviderRepository extends CommonUserRepository<Provider> {

    @Query("SELECT u.* FROM users u INNER JOIN providers p ON u.id = p.id_provider INNER JOIN work_provider wp ON u.id = wp.provider_id WHERE wp.work_id = :workId")
    Flux<Provider> findByWorkId(@Param("workId") int workId);

    @Query("SELECT DISTINCT u.* FROM users u INNER JOIN providers p ON u.id = p.id_provider INNER JOIN work_provider wp ON u.id = wp.provider_id INNER JOIN works w ON wp.work_id = w.id WHERE w.target_customer = 'retail'")
    Flux<Provider> findAllWithRetailWorks();

    @Query("SELECT DISTINCT u.* FROM users u INNER JOIN providers p ON u.id = p.id_provider INNER JOIN work_provider wp ON u.id = wp.provider_id INNER JOIN works w ON wp.work_id = w.id WHERE w.target_customer = 'corporate'")
    Flux<Provider> findAllWithCorporateWorks();
}