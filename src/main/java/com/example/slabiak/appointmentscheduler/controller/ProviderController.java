package com.example.slabiak.appointmentscheduler.controller;

import com.example.slabiak.appointmentscheduler.entity.WorkingPlan;
import com.example.slabiak.appointmentscheduler.model.ChangePasswordForm;
import com.example.slabiak.appointmentscheduler.model.TimePeroid;
import com.example.slabiak.appointmentscheduler.model.UserForm;
import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import com.example.slabiak.appointmentscheduler.service.AppointmentService;
import com.example.slabiak.appointmentscheduler.service.UserService;
import com.example.slabiak.appointmentscheduler.service.WorkService;
import com.example.slabiak.appointmentscheduler.service.WorkingPlanService;
import com.example.slabiak.appointmentscheduler.validation.groups.CreateProvider;
import com.example.slabiak.appointmentscheduler.validation.groups.CreateUser;
import com.example.slabiak.appointmentscheduler.validation.groups.UpdateProvider;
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
@RequestMapping("/providers")
public class ProviderController {

    private final UserService userService;
    private final WorkService workService;
    private final WorkingPlanService workingPlanService;
    private final AppointmentService appointmentService;

    public ProviderController(UserService userService, WorkService workService, WorkingPlanService workingPlanService, AppointmentService appointmentService) {
        this.userService = userService;
        this.workService = workService;
        this.workingPlanService = workingPlanService;
        this.appointmentService = appointmentService;
    }


    @GetMapping("/all")
    public Mono<String> showAllProviders(Model model) {
        model.addAttribute("providers", userService.getAllProviders());
        return Mono.just("users/listProviders");
    }

    @GetMapping("/{id}")
    public Mono<String> showProviderDetails(@PathVariable("id") int providerId, Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        if (currentUser.getId() != providerId && !currentUser.hasRole("ROLE_ADMIN")) {
            return Mono.error(new org.springframework.security.access.AccessDeniedException("Unauthorized"));
        }

        Mono<UserForm> userFormMono = userService.getProviderById(providerId).map(UserForm::new);
        Mono<Long> scheduledAppointmentsMono = appointmentService.getNumberOfScheduledAppointmentsForUser(providerId);
        Mono<Long> canceledAppointmentsMono = appointmentService.getNumberOfCanceledAppointmentsForUser(providerId);

        return Mono.zip(userFormMono, scheduledAppointmentsMono, canceledAppointmentsMono)
                .map(tuple -> {
                    if (!model.containsAttribute("user")) {
                        model.addAttribute("user", tuple.getT1());
                    }
                    if (!model.containsAttribute("passwordChange")) {
                        model.addAttribute("passwordChange", new ChangePasswordForm(providerId));
                    }
                    model.addAttribute("account_type", "provider");
                    model.addAttribute("formActionProfile", "/providers/update/profile");
                    model.addAttribute("formActionPassword", "/providers/update/password");
                    model.addAttribute("allWorks", workService.getAllWorks());
                    model.addAttribute("numberOfScheduledAppointments", tuple.getT2());
                    model.addAttribute("numberOfCanceledAppointments", tuple.getT3());
                    return "users/updateUserForm";
                });
    }

    @PostMapping("/update/profile")
    public Mono<String> processProviderUpdate(@Validated({UpdateUser.class, UpdateProvider.class}) @ModelAttribute("user") UserForm userUpdateData, BindingResult bindingResult, Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("org.springframework.validation.BindingResult.user", bindingResult);
            return showProviderDetails(userUpdateData.getId(), model, currentUser);
        }
        return userService.updateProviderProfile(userUpdateData)
                .then(Mono.just("redirect:/providers/" + userUpdateData.getId()));
    }

    @GetMapping("/new")
    public Mono<String> showProviderRegistrationForm(Model model) {
        if (!model.containsAttribute("user")) model.addAttribute("user", new UserForm());
        model.addAttribute("account_type", "provider");
        model.addAttribute("registerAction", "/providers/new");
        model.addAttribute("allWorks", workService.getAllWorks());
        return Mono.just("users/createUserForm");
    }

    @PostMapping("/new")
    public Mono<String> processProviderRegistrationForm(@Validated({CreateUser.class, CreateProvider.class}) @ModelAttribute("user") UserForm userForm, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("org.springframework.validation.BindingResult.user", bindingResult);
            model.addAttribute("user", userForm);
            return showProviderRegistrationForm(model);
        }
        return userService.saveNewProvider(userForm)
                .then(Mono.just("redirect:/providers/all"));
    }

    @PostMapping("/delete")
    public Mono<String> processDeleteProviderRequest(@RequestParam("providerId") int providerId) {
        return userService.deleteUserById(providerId)
                .then(Mono.just("redirect:/providers/all"));
    }

    @GetMapping("/availability")
    public Mono<String> showProviderAvailability(Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return workingPlanService.getWorkingPlanByProviderId(currentUser.getId())
                .map(workingPlan -> {
                    model.addAttribute("plan", workingPlan);
                    model.addAttribute("breakModel", new TimePeroid());
                    return "users/showOrUpdateProviderAvailability";
                });
    }

    @PostMapping("/availability")
    public Mono<String> processProviderWorkingPlanUpdate(@ModelAttribute("plan") WorkingPlan plan) {
        return workingPlanService.updateWorkingPlan(plan)
                .then(Mono.just("redirect:/providers/availability"));
    }

    @PostMapping("/availability/breakes/add")
    public Mono<String> processProviderAddBreak(@ModelAttribute("breakModel") TimePeroid breakToAdd, @RequestParam("planId") int planId, @RequestParam("dayOfWeek") String dayOfWeek) {
        return workingPlanService.addBreakToWorkingPlan(breakToAdd, planId, dayOfWeek)
                .then(Mono.just("redirect:/providers/availability"));
    }

    @PostMapping("/availability/breakes/delete")
    public Mono<String> processProviderDeleteBreak(@ModelAttribute("breakModel") TimePeroid breakToDelete, @RequestParam("planId") int planId, @RequestParam("dayOfWeek") String dayOfWeek) {
        return workingPlanService.deleteBreakFromWorkingPlan(breakToDelete, planId, dayOfWeek)
                .then(Mono.just("redirect:/providers/availability"));
    }

    @PostMapping("/update/password")
    public Mono<String> processProviderPasswordUpdate(@Valid @ModelAttribute("passwordChange") ChangePasswordForm passwordChange, BindingResult bindingResult, Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("org.springframework.validation.BindingResult.passwordChange", bindingResult);
            return showProviderDetails(passwordChange.getId(), model, currentUser);
        }
        return userService.updateUserPassword(passwordChange)
                .then(Mono.just("redirect:/providers/" + passwordChange.getId()));
    }
}