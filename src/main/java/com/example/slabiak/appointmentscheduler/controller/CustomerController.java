package com.example.slabiak.appointmentscheduler.controller;

import com.example.slabiak.appointmentscheduler.entity.user.customer.Customer;
import com.example.slabiak.appointmentscheduler.model.ChangePasswordForm;
import com.example.slabiak.appointmentscheduler.model.UserForm;
import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import com.example.slabiak.appointmentscheduler.service.AppointmentService;
import com.example.slabiak.appointmentscheduler.service.UserService;
import com.example.slabiak.appointmentscheduler.validation.groups.CreateCorporateCustomer;
import com.example.slabiak.appointmentscheduler.validation.groups.CreateUser;
import com.example.slabiak.appointmentscheduler.validation.groups.UpdateCorporateCustomer;
import com.example.slabiak.appointmentscheduler.validation.groups.UpdateUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/customers")
public class CustomerController {

    private final UserService userService;
    private final AppointmentService appointmentService;

    public CustomerController(UserService userService, AppointmentService appointmentService) {
        this.userService = userService;
        this.appointmentService = appointmentService;
    }

    @GetMapping("/all")
    public Mono<String> showAllCustomers(Model model) {
        model.addAttribute("customers", userService.getAllCustomers());
        return Mono.just("users/listCustomers");
    }

    @GetMapping("/{id}")
    public Mono<String> showCustomerDetails(@PathVariable int id, Model model) {
        Mono<Customer> customerMono = userService.getCustomerById(id);

        return customerMono.flatMap(customer -> {
            Mono<UserForm> userFormMono;
            if (customer.hasRole("ROLE_CUSTOMER_CORPORATE")) {
                userFormMono = userService.getCorporateCustomerById(id).map(UserForm::new);
                model.addAttribute("account_type", "customer_corporate");
                model.addAttribute("formActionProfile", "/customers/corporate/update/profile");
            } else if (customer.hasRole("ROLE_CUSTOMER_RETAIL")) {
                userFormMono = userService.getRetailCustomerById(id).map(UserForm::new);
                model.addAttribute("account_type", "customer_retail");
                model.addAttribute("formActionProfile", "/customers/retail/update/profile");
            } else {
                return Mono.error(new IllegalStateException("Customer has no valid retail/corporate role."));
            }

            Mono<Long> scheduledAppointmentsMono = appointmentService.getNumberOfScheduledAppointmentsForUser(id);
            Mono<Long> canceledAppointmentsMono = appointmentService.getNumberOfCanceledAppointmentsForUser(id);

            return Mono.zip(userFormMono, scheduledAppointmentsMono, canceledAppointmentsMono)
                    .map(tuple -> {
                        if (!model.containsAttribute("user")) {
                            model.addAttribute("user", tuple.getT1());
                        }
                        if (!model.containsAttribute("passwordChange")) {
                            model.addAttribute("passwordChange", new ChangePasswordForm(id));
                        }
                        model.addAttribute("formActionPassword", "/customers/update/password");
                        model.addAttribute("numberOfScheduledAppointments", tuple.getT2());
                        model.addAttribute("numberOfCanceledAppointments", tuple.getT3());
                        return "users/updateUserForm";
                    });
        });
    }

    @PostMapping("/corporate/update/profile")
    public Mono<String> processCorporateCustomerProfileUpdate(@Validated({UpdateUser.class, UpdateCorporateCustomer.class}) @ModelAttribute("user") UserForm user, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("org.springframework.validation.BindingResult.user", bindingResult);
            return showCustomerDetails(user.getId(), model);
        }
        return userService.updateCorporateCustomerProfile(user)
                .then(Mono.just("redirect:/customers/" + user.getId()));
    }

    @PostMapping("/retail/update/profile")
    public Mono<String> processRetailCustomerProfileUpdate(@Validated({UpdateUser.class}) @ModelAttribute("user") UserForm user, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("org.springframework.validation.BindingResult.user", bindingResult);
            return showCustomerDetails(user.getId(), model);
        }
        return userService.updateRetailCustomerProfile(user)
                .then(Mono.just("redirect:/customers/" + user.getId()));
    }


    @GetMapping("/new/{customer_type}")
    public Mono<String> showCustomerRegistrationForm(@PathVariable("customer_type") String customerType, Model model, @AuthenticationPrincipal Mono<CustomUserDetails> currentUserMono) {
        return currentUserMono
                .flatMap(principal -> Mono.just("redirect:/"))
                .switchIfEmpty(Mono.defer(() -> {
                    if (customerType.equals("corporate")) {
                        model.addAttribute("account_type", "customer_corporate");
                        model.addAttribute("registerAction", "/customers/new/corporate");
                    } else if (customerType.equals("retail")) {
                        model.addAttribute("account_type", "customer_retail");
                        model.addAttribute("registerAction", "/customers/new/retail");
                    } else {
                        return Mono.error(new RuntimeException("Invalid customer type"));
                    }
                    if (!model.containsAttribute("user")) {
                        model.addAttribute("user", new UserForm());
                    }
                    return Mono.just("users/createUserForm");
                }));
    }


    @PostMapping("/new/retail")
    public Mono<String> processRetailCustomerRegistration(@Validated({CreateUser.class}) @ModelAttribute("user") UserForm userForm, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            populateModel(model, userForm, "customer_retail", "/customers/new/retail", null);
            return Mono.just("users/createUserForm");
        }
        return userService.saveNewRetailCustomer(userForm)
                .then(Mono.fromRunnable(() -> model.addAttribute("createdUserName", userForm.getUserName())))
                .thenReturn("users/login");
    }

    @PostMapping("/new/corporate")
    public Mono<String> processCorporateCustomerRegistration(@Validated({CreateUser.class, CreateCorporateCustomer.class}) @ModelAttribute("user") UserForm userForm, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            populateModel(model, userForm, "customer_corporate", "/customers/new/corporate", null);
            return Mono.just("users/createUserForm");
        }
        return userService.saveNewCorporateCustomer(userForm)
                .then(Mono.fromRunnable(() -> model.addAttribute("createdUserName", userForm.getUserName())))
                .thenReturn("users/login");
    }


    @PostMapping("/update/password")
    public Mono<String> processCustomerPasswordUpdate(@Valid @ModelAttribute("passwordChange") ChangePasswordForm passwordChange, BindingResult bindingResult, @AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("org.springframework.validation.BindingResult.passwordChange", bindingResult);
            return showCustomerDetails(currentUser.getId(), model);
        }
        return userService.updateUserPassword(passwordChange)
                .then(Mono.just("redirect:/customers/" + currentUser.getId()));
    }

    @PostMapping("/delete")
    public Mono<String> processDeleteCustomerRequest(@RequestParam("customerId") int customerId) {
        return userService.deleteUserById(customerId)
                .then(Mono.just("redirect:/customers/all"));
    }

    private void populateModel(Model model, UserForm user, String account_type, String action, String error) {
        model.addAttribute("user", user);
        model.addAttribute("account_type", account_type);
        model.addAttribute("registerAction", action);
        model.addAttribute("registrationError", error);
    }

}