package com.example.tuyendung.controller;

import com.example.tuyendung.dto.CompanyForm;
import com.example.tuyendung.dto.JobForm;
import com.example.tuyendung.entity.ApplicationStatus;
import com.example.tuyendung.entity.Job;
import com.example.tuyendung.service.ApplicationService;
import com.example.tuyendung.service.Catalog;
import com.example.tuyendung.service.CommentService;
import com.example.tuyendung.service.CompanyImageService;
import com.example.tuyendung.service.CompanyService;
import com.example.tuyendung.service.JobService;
import com.example.tuyendung.entity.Application;
import com.example.tuyendung.entity.JobStatus;
import com.example.tuyendung.service.InterviewService;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/employer")
public class EmployerController {

    private static final Map<String, List<ApplicationStatus>> VIEWS = Map.of(
            "pending", List.of(ApplicationStatus.SUBMITTED, ApplicationStatus.REVIEWING),
            "accepted", List.of(ApplicationStatus.ACCEPTED),
            "rejected", List.of(ApplicationStatus.REJECTED));
    private static final Map<String, String> VIEW_TITLES = Map.of(
            "pending", "Ứng viên đang chờ", "accepted", "Hồ sơ đã nhận", "rejected", "Hồ sơ đã bỏ qua");

    private final InterviewService interviewService;
    private final CommentService commentService;
    private final CompanyService companyService;
    private final JobService jobService;

    private final CompanyImageService imageService;
    private final ApplicationService applicationService;

    public EmployerController(CompanyService companyService, JobService jobService,
                              CompanyImageService imageService, ApplicationService applicationService,
                              InterviewService interviewService,
                              CommentService commentService) {
        this.commentService = commentService;
        this.interviewService = interviewService;
        this.applicationService = applicationService;
        this.imageService = imageService;
        this.companyService = companyService;
        this.jobService = jobService;
    }

    @GetMapping
    public String overview(Principal principal, Model model) {
        var company = companyService.findByOwner(principal.getName());
        if (company.isEmpty()) {
            return "redirect:/employer/company";
        }
        var applications = applicationService.findForEmployer(principal.getName());
        model.addAttribute("company", company.get());
        model.addAttribute("unanswered", commentService.findForEmployer(principal.getName()).stream()
                .filter(t -> t.replies().isEmpty()).count());
        model.addAttribute("views", jobService.findByOwner(principal.getName()).stream()
                .mapToLong(job -> job.getViews()).sum());
        model.addAttribute("openJobs", jobService.findByOwner(principal.getName()).stream()
                .filter(job -> job.getStatus() == JobStatus.OPEN).count());
        model.addAttribute("waiting", count(applications, "pending"));
        model.addAttribute("accepted", count(applications, "accepted"));
        model.addAttribute("rejected", count(applications, "rejected"));
        model.addAttribute("interviews", interviewService.findForEmployer(principal.getName()));
        return "employer/overview";
    }

    @GetMapping("/jobs")
    public String jobs(Principal principal, Model model) {
        var company = companyService.findByOwner(principal.getName());
        if (company.isEmpty()) {
            return "redirect:/employer/company";
        }
        model.addAttribute("company", company.get());
        model.addAttribute("jobs", jobService.findByOwner(principal.getName()));
        return "employer/jobs";
    }

    @GetMapping("/candidates/{view}")
    public String candidates(@PathVariable String view, Principal principal, Model model) {
        if (!VIEWS.containsKey(view)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("view", view);
        model.addAttribute("title", VIEW_TITLES.get(view));
        model.addAttribute("applications", applicationService.findForEmployer(principal.getName()).stream()
                .filter(a -> VIEWS.get(view).contains(a.getStatus())).toList());
        return "employer/candidates";
    }

    @GetMapping("/questions")
    public String questions(Principal principal, Model model) {
        model.addAttribute("threads", commentService.findForEmployer(principal.getName()));
        return "employer/questions";
    }

    @GetMapping("/interviews")
    public String interviews(Principal principal, Model model) {
        model.addAttribute("interviews", interviewService.findForEmployer(principal.getName()));
        return "employer/interviews";
    }

    @PostMapping("/applications/{id}/interview")
    public String schedule(@PathVariable Long id,
                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startsAt,
                           @RequestParam String place, @RequestParam(defaultValue = "") String note,
                           Principal principal) {
        interviewService.schedule(id, principal.getName(), startsAt, place, note);
        return "redirect:/employer/interviews";
    }

    private static long count(List<Application> applications, String view) {
        return applications.stream().filter(a -> VIEWS.get(view).contains(a.getStatus())).count();
    }

    @GetMapping("/company")
    public String companyForm(Principal principal, Model model) {
        CompanyForm form = new CompanyForm();
        companyService.findByOwner(principal.getName()).ifPresent(company -> {
            model.addAttribute("images", imageService.findByCompany(company.getId()));
            form.setFacilities(company.getFacilities());
            form.setBenefits(company.getBenefits());
            form.setName(company.getName());
            form.setAddress(company.getAddress());
            form.setDescription(company.getDescription());
        });
        model.addAttribute("form", form);
        return "employer/company";
    }

    @PostMapping("/company")
    public String saveCompany(@Valid @ModelAttribute("form") CompanyForm form, BindingResult result,
                              Principal principal, Model model) {
        if (result.hasErrors()) {
            companyService.findByOwner(principal.getName()).ifPresent(
                    company -> model.addAttribute("images", imageService.findByCompany(company.getId())));
            return "employer/company";
        }
        companyService.save(principal.getName(), form);
        return "redirect:/employer/jobs";
    }

    @PostMapping("/company/images")
    public String addImages(@RequestParam("files") List<MultipartFile> files, Principal principal,
                            RedirectAttributes redirect) {
        var company = companyService.findByOwner(principal.getName());
        if (company.isPresent()) {
            String error = imageService.add(company.get(), files);
            if (error != null) {
                redirect.addFlashAttribute("imageError", error);
            }
        }
        return "redirect:/employer/company";
    }

    @PostMapping("/company/images/{id}/delete")
    public String deleteImage(@PathVariable Long id, Principal principal) {
        imageService.delete(id, principal.getName());
        return "redirect:/employer/company";
    }

    @GetMapping("/jobs/new")
    public String newJob(Principal principal, Model model) {
        if (companyService.findByOwner(principal.getName()).isEmpty()) {
            return "redirect:/employer/company";
        }
        model.addAttribute("form", new JobForm());
        model.addAttribute("action", "/employer/jobs/new");
        return "employer/job-form";
    }

    @PostMapping("/jobs/new")
    public String createJob(@Valid @ModelAttribute("form") JobForm form, BindingResult result,
                            Principal principal, Model model) {
        var company = companyService.findByOwner(principal.getName());
        if (company.isEmpty()) {
            return "redirect:/employer/company";
        }
        if (invalid(form, result)) {
            model.addAttribute("action", "/employer/jobs/new");
            return "employer/job-form";
        }
        jobService.create(company.get(), form);
        return "redirect:/employer/jobs";
    }

    @GetMapping("/jobs/{id}/edit")
    public String editJob(@PathVariable Long id, Principal principal, Model model) {
        Job job = jobService.getOwned(id, principal.getName());
        JobForm form = new JobForm();
        form.setTitle(job.getTitle());
        form.setDescription(job.getDescription());
        form.setHighlight(job.getHighlight());
        form.setRequirements(job.getRequirements());
        form.setSkills(new ArrayList<>(JobService.skillsOf(job)));
        form.setCategory(job.getCategory());
        form.setLocation(job.getLocation());
        form.setSalaryMin(job.getSalaryMin());
        form.setSalaryMax(job.getSalaryMax());
        form.setDeadline(job.getDeadline());
        model.addAttribute("form", form);
        model.addAttribute("action", "/employer/jobs/" + id + "/edit");
        return "employer/job-form";
    }

    @PostMapping("/jobs/{id}/edit")
    public String updateJob(@PathVariable Long id, @Valid @ModelAttribute("form") JobForm form,
                            BindingResult result, Principal principal, Model model) {
        if (invalid(form, result)) {
            model.addAttribute("action", "/employer/jobs/" + id + "/edit");
            return "employer/job-form";
        }
        jobService.update(id, principal.getName(), form);
        return "redirect:/employer/jobs";
    }

    @PostMapping("/jobs/{id}/close")
    public String closeJob(@PathVariable Long id, Principal principal) {
        jobService.close(id, principal.getName());
        return "redirect:/employer/jobs";
    }

    @GetMapping("/jobs/{id}/applications")
    public String applications(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("job", jobService.getOwned(id, principal.getName()));
        model.addAttribute("applications", applicationService.findForJob(id, principal.getName()));
        return "employer/applications";
    }

    @PostMapping("/applications/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam ApplicationStatus status,
                               Principal principal) {
        Long jobId = applicationService.changeStatus(id, principal.getName(), status);
        return "redirect:/employer/jobs/" + jobId + "/applications";
    }

    private boolean invalid(JobForm form, BindingResult result) {
        if (form.getSalaryMin() != null && form.getSalaryMax() != null
                && form.getSalaryMin() > form.getSalaryMax()) {
            result.rejectValue("salaryMax", "range", "Lương tối đa phải lớn hơn hoặc bằng lương tối thiểu");
        }
        // Không tin dữ liệu gửi lên: chỉ nhận giá trị có trong danh sách
        if (form.getCategory() != null && !form.getCategory().isBlank()
                && !Catalog.CATEGORIES.contains(form.getCategory())) {
            result.rejectValue("category", "invalid", "Nhóm vị trí không hợp lệ");
        }
        if (form.getLocation() != null && !form.getLocation().isBlank()
                && !Catalog.REGIONS.contains(form.getLocation())) {
            result.rejectValue("location", "invalid", "Khu vực không hợp lệ");
        }
        if (!Catalog.SKILLS.containsAll(form.getSkills())) {
            result.rejectValue("skills", "invalid", "Kỹ năng không hợp lệ");
        }
        return result.hasErrors();
    }
}
