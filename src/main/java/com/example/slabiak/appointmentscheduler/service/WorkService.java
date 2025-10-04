package com.example.slabiak.appointmentscheduler.service;

import com.example.slabiak.appointmentscheduler.entity.Work;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface WorkService {
    Mono<Void> createNewWork(Work work);

    Mono<Work> getWorkById(int workId);

    Flux<Work> getAllWorks();

    Flux<Work> getWorksByProviderId(int providerId);

    Flux<Work> getRetailCustomerWorks();

    Flux<Work> getCorporateCustomerWorks();

    Flux<Work> getWorksForRetailCustomerByProviderId(int providerId);

    Flux<Work> getWorksForCorporateCustomerByProviderId(int providerId);

    Mono<Void> updateWork(Work work);

    Mono<Void> deleteWorkById(int workId);

    Mono<Boolean> isWorkForCustomer(int workId, int customerId);
}
