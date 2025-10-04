package com.example.slabiak.appointmentscheduler.service;


import com.example.slabiak.appointmentscheduler.entity.Work;
import com.example.slabiak.appointmentscheduler.entity.user.Role;
import com.example.slabiak.appointmentscheduler.entity.user.User;
import com.example.slabiak.appointmentscheduler.entity.user.customer.CorporateCustomer;
import com.example.slabiak.appointmentscheduler.entity.user.customer.Customer;
import com.example.slabiak.appointmentscheduler.entity.user.customer.RetailCustomer;
import com.example.slabiak.appointmentscheduler.entity.user.provider.Provider;
import com.example.slabiak.appointmentscheduler.model.ChangePasswordForm;
import com.example.slabiak.appointmentscheduler.model.UserForm;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UserService {
    /*
     * User
     * */
    Mono<Boolean> userExists(String userName);

    Mono<User> getUserById(int userId);

    Mono<User> getUserByUsername(String userName);

    Flux<User> getUsersByRoleName(String roleName);

    Flux<User> getAllUsers();

    Mono<Void> deleteUserById(int userId);

    Mono<Void> updateUserPassword(ChangePasswordForm passwordChangeForm);

    /*
     * Provider
     * */
    Mono<Provider> getProviderById(int providerId);

    Flux<Provider> getProvidersWithRetailWorks();

    Flux<Provider> getProvidersWithCorporateWorks();

    Flux<Provider> getProvidersByWork(Work work);

    Flux<Provider> getAllProviders();

    Mono<Void> saveNewProvider(UserForm userForm);

    Mono<Void> updateProviderProfile(UserForm updateData);

    Flux<Role> getRolesForProvider();

    /*
     * Customer
     * */
    Mono<Customer> getCustomerById(int customerId);

    Flux<Customer> getAllCustomers();

    /*
     * RetailCustomer
     * */
    Mono<RetailCustomer> getRetailCustomerById(int retailCustomerId);

    Mono<Void> saveNewRetailCustomer(UserForm userForm);

    Mono<Void> updateRetailCustomerProfile(UserForm updateData);

    Flux<Role> getRolesForRetailCustomer();

    /*
     * CorporateCustomer
     * */
    Mono<CorporateCustomer> getCorporateCustomerById(int corporateCustomerId);

    Flux<RetailCustomer> getAllRetailCustomers();

    Mono<Void> saveNewCorporateCustomer(UserForm userForm);

    Mono<Void> updateCorporateCustomerProfile(UserForm updateData);

    Flux<Role> getRoleForCorporateCustomers();


}

