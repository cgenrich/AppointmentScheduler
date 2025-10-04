package com.example.slabiak.appointmentscheduler.service.impl;

import com.example.slabiak.appointmentscheduler.dao.RoleRepository;
import com.example.slabiak.appointmentscheduler.dao.user.UserRepository;
import com.example.slabiak.appointmentscheduler.dao.user.customer.CorporateCustomerRepository;
import com.example.slabiak.appointmentscheduler.dao.user.customer.CustomerRepository;
import com.example.slabiak.appointmentscheduler.dao.user.customer.RetailCustomerRepository;
import com.example.slabiak.appointmentscheduler.dao.user.provider.ProviderRepository;
import com.example.slabiak.appointmentscheduler.entity.Work;
import com.example.slabiak.appointmentscheduler.entity.WorkingPlan;
import com.example.slabiak.appointmentscheduler.entity.user.Role;
import com.example.slabiak.appointmentscheduler.entity.user.User;
import com.example.slabiak.appointmentscheduler.entity.user.customer.CorporateCustomer;
import com.example.slabiak.appointmentscheduler.entity.user.customer.Customer;
import com.example.slabiak.appointmentscheduler.entity.user.customer.RetailCustomer;
import com.example.slabiak.appointmentscheduler.entity.user.provider.Provider;
import com.example.slabiak.appointmentscheduler.model.ChangePasswordForm;
import com.example.slabiak.appointmentscheduler.model.UserForm;
import com.example.slabiak.appointmentscheduler.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.HashSet;

@Service
public class UserServiceImpl implements UserService {

    private final ProviderRepository providerRepository;
    private final CustomerRepository customerRepository;
    private final CorporateCustomerRepository corporateCustomerRepository;
    private final RetailCustomerRepository retailCustomerRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(ProviderRepository providerRepository, CustomerRepository customerRepository, CorporateCustomerRepository corporateCustomerRepository, RetailCustomerRepository retailCustomerRepository, UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.providerRepository = providerRepository;
        this.customerRepository = customerRepository;
        this.corporateCustomerRepository = corporateCustomerRepository;
        this.retailCustomerRepository = retailCustomerRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Mono<Boolean> userExists(String userName) {
        return userRepository.findByUserName(userName).hasElement();
    }

    @Override
    @PreAuthorize("#userId == principal.id")
    public Mono<User> getUserById(int userId) {
        return userRepository.findById(userId)
                .switchIfEmpty(Mono.error(new UsernameNotFoundException("User not found")));
    }

    @Override
    @PreAuthorize("#customerId == principal.id or hasRole('ADMIN')")
    public Mono<Customer> getCustomerById(int customerId) {
        return customerRepository.findById(customerId)
                .switchIfEmpty(Mono.error(new UsernameNotFoundException("Customer not found")));
    }

    @Override
    public Mono<Provider> getProviderById(int providerId) {
        return providerRepository.findById(providerId)
                .switchIfEmpty(Mono.error(new UsernameNotFoundException("Provider not found!")));
    }

    @Override
    @PreAuthorize("#retailCustomerId == principal.id or hasRole('ADMIN')")
    public Mono<RetailCustomer> getRetailCustomerById(int retailCustomerId) {
        return retailCustomerRepository.findById(retailCustomerId)
                .switchIfEmpty(Mono.error(new UsernameNotFoundException("Retail customer not found!")));
    }

    @Override
    @PreAuthorize("#corporateCustomerId == principal.id or hasRole('ADMIN')")
    public Mono<CorporateCustomer> getCorporateCustomerById(int corporateCustomerId) {
        return corporateCustomerRepository.findById(corporateCustomerId)
                .switchIfEmpty(Mono.error(new UsernameNotFoundException("Corporate customer not found!")));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Flux<Provider> getAllProviders() {
        return providerRepository.findAll();
    }

    @Override
    public Flux<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Override
    public Flux<RetailCustomer> getAllRetailCustomers() {
        return retailCustomerRepository.findAll();
    }


    @Override
    public Mono<User> getUserByUsername(String userName) {
        return userRepository.findByUserName(userName)
                .switchIfEmpty(Mono.error(new UsernameNotFoundException("User not found!")));
    }

    @Override
    public Flux<User> getUsersByRoleName(String roleName) {
        return userRepository.findByRoleName(roleName);
    }

    @Override
    public Flux<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Mono<Void> deleteUserById(int userId) {
        return userRepository.deleteById(userId);
    }

    @Override
    public Flux<Provider> getProvidersWithRetailWorks() {
        return providerRepository.findAllWithRetailWorks();
    }

    @Override
    public Flux<Provider> getProvidersWithCorporateWorks() {
        return providerRepository.findAllWithCorporateWorks();
    }

    @Override
    public Flux<Provider> getProvidersByWork(Work work) {
        return providerRepository.findByWorkId(work.getId());
    }

    @Override
    @PreAuthorize("#passwordChangeForm.id == principal.id")
    public Mono<Void> updateUserPassword(ChangePasswordForm passwordChangeForm) {
        return userRepository.findById(passwordChangeForm.getId())
                .flatMap(user -> {
                    user.setPassword(passwordEncoder.encode(passwordChangeForm.getPassword()));
                    return userRepository.save(user);
                }).then();
    }

    @Override
    @PreAuthorize("#updateData.id == principal.id or hasRole('ADMIN')")
    public Mono<Void> updateProviderProfile(UserForm updateData) {
        return providerRepository.findById(updateData.getId())
                .flatMap(provider -> {
                    provider.update(updateData);
                    return providerRepository.save(provider);
                }).then();
    }

    @Override
    @PreAuthorize("#updateData.id == principal.id or hasRole('ADMIN')")
    public Mono<Void> updateRetailCustomerProfile(UserForm updateData) {
        return retailCustomerRepository.findById(updateData.getId())
                .flatMap(retailCustomer -> {
                    retailCustomer.update(updateData);
                    return retailCustomerRepository.save(retailCustomer);
                }).then();
    }

    @Override
    @PreAuthorize("#updateData.id == principal.id or hasRole('ADMIN')")
    public Mono<Void> updateCorporateCustomerProfile(UserForm updateData) {
        return corporateCustomerRepository.findById(updateData.getId())
                .flatMap(corporateCustomer -> {
                    corporateCustomer.update(updateData);
                    return corporateCustomerRepository.save(corporateCustomer);
                }).then();
    }

    @Override
    public Mono<Void> saveNewRetailCustomer(UserForm userForm) {
        return getRolesForRetailCustomer().collectList()
                .flatMap(roles -> {
                    RetailCustomer retailCustomer = new RetailCustomer(userForm, passwordEncoder.encode(userForm.getPassword()), new HashSet<>(roles));
                    return retailCustomerRepository.save(retailCustomer);
                }).then();
    }

    @Override
    public Mono<Void> saveNewCorporateCustomer(UserForm userForm) {
        return getRoleForCorporateCustomers().collectList()
                .flatMap(roles -> {
                    CorporateCustomer corporateCustomer = new CorporateCustomer(userForm, passwordEncoder.encode(userForm.getPassword()), new HashSet<>(roles));
                    return corporateCustomerRepository.save(corporateCustomer);
                }).then();
    }

    @Override
    public Mono<Void> saveNewProvider(UserForm userForm) {
        return getRolesForProvider().collectList()
                .map(roles -> {
                    WorkingPlan workingPlan = WorkingPlan.generateDefaultWorkingPlan();
                    return new Provider(userForm, passwordEncoder.encode(userForm.getPassword()), new HashSet<>(roles), workingPlan);
                })
                .flatMap(providerRepository::save)
                .then();
    }

    @Override
    public Flux<Role> getRolesForRetailCustomer() {
        return Flux.concat(
                roleRepository.findByName("ROLE_CUSTOMER_RETAIL"),
                roleRepository.findByName("ROLE_CUSTOMER")
        );
    }

    @Override
    public Flux<Role> getRoleForCorporateCustomers() {
        return Flux.concat(
                roleRepository.findByName("ROLE_CUSTOMER_CORPORATE"),
                roleRepository.findByName("ROLE_CUSTOMER")
        );
    }

    @Override
    public Flux<Role> getRolesForProvider() {
        return roleRepository.findByName("ROLE_PROVIDER").flux();
    }
}