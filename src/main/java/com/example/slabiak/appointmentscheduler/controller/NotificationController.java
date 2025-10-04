package com.example.slabiak.appointmentscheduler.controller;

import com.example.slabiak.appointmentscheduler.security.CustomUserDetails;
import com.example.slabiak.appointmentscheduler.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping()
    public Mono<String> showUserNotificationList(Model model, @AuthenticationPrincipal CustomUserDetails currentUser) {
        model.addAttribute("notifications", notificationService.getAll(currentUser.getId()));
        return Mono.just("notifications/listNotifications");
    }

    @GetMapping("/{notificationId}")
    public Mono<String> showNotification(@PathVariable("notificationId") int notificationId, @AuthenticationPrincipal CustomUserDetails currentUser) {
        return notificationService.getNotificationById(notificationId)
                .flatMap(notification -> notificationService.markAsRead(notificationId, currentUser.getId())
                        .thenReturn("redirect:" + notification.getUrl()));
    }

    @PostMapping("/markAllAsRead")
    public Mono<String> processMarkAllAsRead(@AuthenticationPrincipal CustomUserDetails currentUser) {
        return notificationService.markAllAsRead(currentUser.getId())
                .then(Mono.just("redirect:/notifications"));
    }
}