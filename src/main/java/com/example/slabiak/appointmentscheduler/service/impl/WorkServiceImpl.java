package com.example.slabiak.appointmentscheduler.service.impl;

import com.example.slabiak.appointmentscheduler.dao.WorkRepository;
import com.example.slabiak.appointmentscheduler.entity.Work;
import com.example.slabiak.appointmentscheduler.exception.WorkNotFoundException;
import com.example.slabiak.appointmentscheduler.service.UserService;
import com.example.slabiak.appointmentscheduler.service.WorkService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class WorkServiceImpl implements WorkService {

    private final WorkRepository workRepository;
    private final UserService userService;

    public WorkServiceImpl(WorkRepository workRepository, UserService userService) {
        this.workRepository = workRepository;
        this.userService = userService;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Mono<Void> createNewWork(Work work) {
        return workRepository.save(work).then();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Mono<Void> updateWork(Work workUpdateData) {
        return getWorkById(workUpdateData.getId())
                .flatMap(work -> {
                    work.setName(workUpdateData.getName());
                    work.setPrice(workUpdateData.getPrice());
                    work.setDuration(workUpdateData.getDuration());
                    work.setDescription(workUpdateData.getDescription());
                    work.setEditable(workUpdateData.getEditable());
                    work.setTargetCustomer(workUpdateData.getTargetCustomer());
                    return workRepository.save(work);
                }).then();
    }

    @Override
    public Mono<Work> getWorkById(int workId) {
        return workRepository.findById(workId)
                .switchIfEmpty(Mono.error(new WorkNotFoundException()));
    }

    @Override
    public Flux<Work> getAllWorks() {
        return workRepository.findAll();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Mono<Void> deleteWorkById(int workId) {
        return workRepository.deleteById(workId);
    }

    @Override
    public Mono<Boolean> isWorkForCustomer(int workId, int customerId) {
        return Mono.zip(
                userService.getCustomerById(customerId),
                getWorkById(workId)
        ).map(tuple -> {
            com.example.slabiak.appointmentscheduler.entity.user.customer.Customer customer = tuple.getT1();
            Work work = tuple.getT2();
            if (customer.hasRole("ROLE_CUSTOMER_RETAIL") && !work.getTargetCustomer().equals("retail")) {
                return false;
            } else {
                return !customer.hasRole("ROLE_CUSTOMER_CORPORATE") || work.getTargetCustomer().equals("corporate");
            }
        });
    }

    @Override
    public Flux<Work> getWorksByProviderId(int providerId) {
        return workRepository.findByProviderId(providerId);
    }

    @Override
    public Flux<Work> getRetailCustomerWorks() {
        return workRepository.findByTargetCustomer("retail");
    }

    @Override
    public Flux<Work> getCorporateCustomerWorks() {
        return workRepository.findByTargetCustomer("corporate");
    }

    @Override
    public Flux<Work> getWorksForRetailCustomerByProviderId(int providerId) {
        return workRepository.findByTargetCustomerAndProviderId("retail", providerId);
    }

    @Override
    public Flux<Work> getWorksForCorporateCustomerByProviderId(int providerId) {
        return workRepository.findByTargetCustomerAndProviderId("corporate", providerId);
    }
}