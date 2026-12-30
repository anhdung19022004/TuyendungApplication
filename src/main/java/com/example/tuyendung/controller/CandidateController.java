package com.example.tuyendung.controller;

import com.example.tuyendung.entity.ApplicationStatus;
import com.example.tuyendung.service.ApplicationService;
import com.example.tuyendung.service.InterviewService;
import com.example.tuyendung.service.ResumeService;
import com.example.tuyendung.service.SavedJobService;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CandidateController {

    private final ResumeService resumeService;
    private final ApplicationService applicationService;
    private final InterviewService interviewService;
    private final SavedJobService savedJobService;

    public CandidateController(ResumeService resumeService, ApplicationService applicationService,
                               InterviewService interviewService, SavedJobService savedJobService) {
        this.resumeService = resumeService;
        this.applicationService = applicationService;
        this.interviewService = interviewService;
        this.savedJobService = savedJobService;
    }

    @GetMapping("/candidate")
    public String overview(Principal principal, Model model) {
        String email = principal.getName();
        var applications = applicationService.findByCandidate(email);
        model.addAttribute("applications", applications);
        model.addAttribute("waiting", applications.stream().filter(a -> a.getStatus() == ApplicationStatus.SUBMITTED
                || a.getStatus() == ApplicationStatus.REVIEWING).count());
        model.addAttribute("accepted", applications.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.ACCEPTED).count());
        model.addAttribute("interviews", interviewService.findForCandidate(email));
        model.addAttribute("savedCount", savedJobService.findByCandidate(email).size());
        return "candidate/index";
    }

    @GetMapping("/candidate/resumes")
    public String resumes(Principal principal, Model model) {
        model.addAttribute("resumes", resumeService.findByCandidate(principal.getName()));
        return "candidate/resumes";
    }

    @GetMapping("/candidate/applications")
    public String applications(Principal principal, Model model) {
        model.addAttribute("applications", applicationService.findByCandidate(principal.getName()));
        return "candidate/applications";
    }

    @GetMapping("/candidate/interviews")
    public String interviews(Principal principal, Model model) {
        model.addAttribute("interviews", interviewService.findForCandidate(principal.getName()));
        return "candidate/interviews";
    }

    @PostMapping("/candidate/interviews/{id}/respond")
    public String respond(@PathVariable Long id, @RequestParam boolean accept, Principal principal) {
        interviewService.respond(id, principal.getName(), accept);
        return "redirect:/candidate/interviews";
    }

    @GetMapping("/candidate/saved")
    public String saved(Principal principal, Model model) {
        model.addAttribute("jobs", savedJobService.findByCandidate(principal.getName()));
        return "candidate/saved";
    }

    @PostMapping("/candidate/saved/{jobId}")
    public String toggleSaved(@PathVariable Long jobId, Principal principal) {
        savedJobService.toggle(principal.getName(), jobId);
        return "redirect:/jobs/" + jobId;
    }

    @PostMapping("/candidate/resumes")
    public String upload(@RequestParam MultipartFile file, Principal principal, RedirectAttributes redirect) {
        String error = resumeService.upload(principal.getName(), file);
        if (error != null) {
            redirect.addFlashAttribute("resumeError", error);
        }
        return "redirect:/candidate/resumes";
    }

    @PostMapping("/candidate/jobs/{jobId}/apply")
    public String apply(@PathVariable Long jobId, @RequestParam Long resumeId, Principal principal) {
        applicationService.apply(principal.getName(), jobId, resumeId);
        return "redirect:/candidate/applications";
    }

    @PostMapping("/candidate/applications/{id}/withdraw")
    public String withdraw(@PathVariable Long id, Principal principal) {
        applicationService.withdraw(id, principal.getName());
        return "redirect:/candidate/applications";
    }

    /** Dùng chung cho ứng viên (CV của mình) và công ty nhận đơn. */
    @GetMapping("/resumes/{id}")
    public ResponseEntity<Resource> download(@PathVariable Long id, Principal principal) {
        var download = resumeService.download(id, principal.getName());
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(download.fileName()).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(download.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(download.resource());
    }
}
