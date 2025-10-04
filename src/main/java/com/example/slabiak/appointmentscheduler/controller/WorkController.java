package com.example.slabiak.appointmentscheduler.controller;

import com.example.slabiak.appointmentscheduler.entity.Work;
import com.example.slabiak.appointmentscheduler.service.WorkService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/works")
public class WorkController {

    private final WorkService workService;

    public WorkController(WorkService workService) {
        this.workService = workService;
    }

    @GetMapping("/all")
    public Mono<String> showAllWorks(Model model) {
        model.addAttribute("works", workService.getAllWorks());
        return Mono.just("works/list");
    }

    @GetMapping("/{workId}")
    public Mono<String> showFormForUpdateWork(@PathVariable("workId") int workId, Model model) {
        model.addAttribute("work", workService.getWorkById(workId));
        return Mono.just("works/createOrUpdateWorkForm");
    }

    @GetMapping("/new")
    public Mono<String> showFormForAddWork(Model model) {
        model.addAttribute("work", new Work());
        return Mono.just("works/createOrUpdateWorkForm");
    }

    @PostMapping("/new")
    public Mono<String> saveWork(@ModelAttribute("work") Work work) {
        Mono<Void> saveOperation;
        if (work.getId() != null) {
            saveOperation = workService.updateWork(work);
        } else {
            saveOperation = workService.createNewWork(work);
        }
        return saveOperation.then(Mono.just("redirect:/works/all"));
    }

    @PostMapping("/delete")
    public Mono<String> deleteWork(@RequestParam("workId") int workId) {
        return workService.deleteWorkById(workId)
                .then(Mono.just("redirect:/works/all"));
    }
}