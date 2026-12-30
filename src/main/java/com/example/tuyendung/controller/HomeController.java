package com.example.tuyendung.controller;

import com.example.tuyendung.entity.Job;
import com.example.tuyendung.service.ApplicationService;
import com.example.tuyendung.service.CommentService;
import com.example.tuyendung.service.CompanyImageService;
import com.example.tuyendung.service.JobService;
import com.example.tuyendung.service.ResumeService;
import com.example.tuyendung.service.SavedJobService;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {

    private static final int PAGE_SIZE = 12;

    private final JobService jobService;
    private final CompanyImageService imageService;
    private final ResumeService resumeService;
    private final ApplicationService applicationService;
    private final SavedJobService savedJobService;
    private final CommentService commentService;

    public HomeController(JobService jobService, CompanyImageService imageService,
                          ResumeService resumeService, ApplicationService applicationService,
                          SavedJobService savedJobService, CommentService commentService) {
        this.commentService = commentService;
        this.savedJobService = savedJobService;
        this.resumeService = resumeService;
        this.applicationService = applicationService;
        this.imageService = imageService;
        this.jobService = jobService;
    }

    /** Dữ liệu cho hai banner bên cạnh: công ty được xem nhiều và kỹ năng đang tuyển nhiều. */
    private void addBanners(Model model) {
        var open = jobService.search("", "", List.of(), "");
        model.addAttribute("featured", open.stream()
                .sorted(Comparator.comparingLong(Job::getViews).reversed())
                .map(Job::getCompany)
                .collect(Collectors.toMap(c -> c.getId(), c -> c, (a, b) -> a, LinkedHashMap::new))
                .values().stream().limit(5).toList());
        model.addAttribute("hotSkills", open.stream()
                .flatMap(job -> JobService.skillsOf(job).stream())
                .collect(Collectors.groupingBy(s -> s, LinkedHashMap::new, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(6).map(Map.Entry::getKey).toList());
    }

    /** Trang giới thiệu cho khách; đã đăng nhập thì vào thẳng khu vực của mình. */
    @GetMapping("/")
    public String landing(HttpServletRequest request, Model model) {
        if (request.isUserInRole("EMPLOYER")) {
            return "redirect:/employer";
        }
        if (request.isUserInRole("ADMIN")) {
            return "redirect:/admin";
        }
        if (request.isUserInRole("CANDIDATE")) {
            return "redirect:/jobs";
        }
        var open = jobService.search("", "", List.of(), "");
        model.addAttribute("jobCount", open.size());
        model.addAttribute("employers", open.stream().map(job -> job.getCompany()).collect(
                Collectors.toMap(c -> c.getId(), c -> c, (a, b) -> a, LinkedHashMap::new)).values().stream().limit(12).toList());
        model.addAttribute("applicationCount",
                applicationService.countPerJob().values().stream().mapToLong(Long::longValue).sum());
        model.addAttribute("companyCount", open.stream().map(job -> job.getCompany().getId()).distinct().count());
        return "landing";
    }

    @GetMapping("/jobs")
    public String home(@RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "") String category,
                       @RequestParam(required = false) List<String> skill,
                       @RequestParam(defaultValue = "") String location,
                       @RequestParam(defaultValue = "1") int page,
                       HttpServletRequest request, Model model) {
        // Nhà tuyển dụng đi tìm ứng viên, không tìm việc
        if (request.isUserInRole("EMPLOYER")) {
            return "redirect:/employer";
        }
        List<String> skills = skill == null ? List.of() : skill;
        model.addAttribute("keyword", keyword);
        model.addAttribute("category", category);
        model.addAttribute("selectedSkills", skills);
        model.addAttribute("location", location);
        var found = jobService.search(keyword, category, skills, location);
        int pages = Math.max(1, (found.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.clamp(page, 1, pages);
        model.addAttribute("total", found.size());
        model.addAttribute("pages", pages);
        model.addAttribute("page", current);
        model.addAttribute("jobs", found.stream().skip((long) (current - 1) * PAGE_SIZE).limit(PAGE_SIZE).toList());
        addBanners(model);
        model.addAttribute("applicants", applicationService.countPerJob());
        return "home";
    }

    @GetMapping("/jobs/{id}")
    public String job(@PathVariable Long id, Principal principal, HttpServletRequest request, Model model) {
        var job = jobService.getPublic(id);
        boolean owner = principal != null && job.getCompany().getOwner().getEmail().equals(principal.getName());
        if (!owner) {
            jobService.addView(id);
        }
        model.addAttribute("owner", owner);
        model.addAttribute("threads", commentService.findForJob(id));
        model.addAttribute("applicantCount", applicationService.countPerJob().getOrDefault(id, 0L));
        model.addAttribute("job", job);
        addBanners(model);
        model.addAttribute("images", imageService.findByCompany(job.getCompany().getId()));
        if (request.isUserInRole("CANDIDATE")) {
            model.addAttribute("resumes", resumeService.findByCandidate(principal.getName()));
            model.addAttribute("saved", savedJobService.isSaved(principal.getName(), id));
            model.addAttribute("applied", applicationService.hasApplied(principal.getName(), id));
        }
        return "job";
    }
}
