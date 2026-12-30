package com.example.tuyendung.controller;

import com.example.tuyendung.service.CompanyImageService;
import com.example.tuyendung.service.JobService;
import com.example.tuyendung.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final JobService jobService;

    private final CompanyImageService imageService;
    private final UserService userService;

    public AdminController(JobService jobService, CompanyImageService imageService,
                           UserService userService) {
        this.userService = userService;
        this.imageService = imageService;
        this.jobService = jobService;
    }

    @GetMapping
    public String pending(Model model) {
        model.addAttribute("jobs", jobService.findPending());
        return "admin/jobs";
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userService.findAll());
        return "admin/users";
    }

    @PostMapping("/users/{id}/lock")
    public String lock(@PathVariable Long id) {
        userService.setEnabled(id, false);
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/unlock")
    public String unlock(@PathVariable Long id) {
        userService.setEnabled(id, true);
        return "redirect:/admin/users";
    }

    @GetMapping("/jobs/{id}")
    public String preview(@PathVariable Long id, Model model) {
        var job = jobService.getForReview(id);
        model.addAttribute("job", job);
        model.addAttribute("images", imageService.findByCompany(job.getCompany().getId()));
        return "job";
    }

    @PostMapping("/jobs/{id}/approve")
    public String approve(@PathVariable Long id) {
        jobService.review(id, true);
        return "redirect:/admin";
    }

    @PostMapping("/jobs/{id}/reject")
    public String reject(@PathVariable Long id) {
        jobService.review(id, false);
        return "redirect:/admin";
    }
}
