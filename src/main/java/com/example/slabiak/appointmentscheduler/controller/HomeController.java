package com.example.slabiak.appointmentscheduler.controller;

import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import com.example.slabiak.appointmentscheduler.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import reactor.core.publisher.Mono;

@Controller
public class HomeController {

    private final UserService userService;

    public HomeController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/")
    public Mono<String> showHome(Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return userService.getUserById(currentUser.getId())
                .map(user -> {
                    model.addAttribute("user", user);
                    return "home";
                });
    }

    @GetMapping("/login")
    public Mono<String> login(@AuthenticationPrincipal Mono<CustomUserDetails> currentUserMono) {
        return currentUserMono
                .flatMap(principal -> Mono.just("redirect:/"))
                .switchIfEmpty(Mono.just("users/login"));
    }

    @GetMapping("/access-denied")
    public Mono<String> showAccessDeniedPage() {
        return Mono.just("access-denied");
    }


}