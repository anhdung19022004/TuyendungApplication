package com.example.tuyendung.service;

import com.example.tuyendung.entity.Application;
import com.example.tuyendung.entity.ApplicationHistory;
import com.example.tuyendung.entity.ApplicationStatus;
import com.example.tuyendung.entity.User;
import com.example.tuyendung.repository.ApplicationHistoryRepository;
import com.example.tuyendung.repository.ApplicationRepository;
import com.example.tuyendung.repository.ResumeRepository;
import com.example.tuyendung.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApplicationService {

    private final ApplicationRepository applications;
    private final ApplicationHistoryRepository history;
    private final ResumeRepository resumes;
    private final UserRepository users;
    private final JobService jobService;

    public ApplicationService(ApplicationRepository applications, ApplicationHistoryRepository history,
                              ResumeRepository resumes, UserRepository users, JobService jobService) {
        this.applications = applications;
        this.history = history;
        this.resumes = resumes;
        this.users = users;
        this.jobService = jobService;
    }

    public boolean hasApplied(String email, Long jobId) {
        return applications.existsByCandidateEmailAndJobId(email, jobId);
    }

    public List<Application> findByCandidate(String email) {
        return applications.findByCandidateEmailOrderByIdDesc(email);
    }

    public List<Application> findForJob(Long jobId, String ownerEmail) {
        return applications.findByJobIdAndJobCompanyOwnerEmailOrderByIdDesc(jobId, ownerEmail);
    }

    /** Số người đã ứng tuyển của từng tin. */
    public Map<Long, Long> countPerJob() {
        return applications.countPerJob().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
    }

    public List<Application> findForEmployer(String ownerEmail) {
        return applications.findByJobCompanyOwnerEmailOrderByIdDesc(ownerEmail);
    }

    @Transactional
    public void apply(String email, Long jobId, Long resumeId) {
        var job = jobService.getPublic(jobId);
        var resume = resumes.findByIdAndCandidateEmail(resumeId, email).orElseThrow(ApplicationService::notFound);
        if (hasApplied(email, jobId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bạn đã ứng tuyển tin này");
        }
        User candidate = users.findByEmail(email).orElseThrow();
        Application application = new Application();
        application.setCandidate(candidate);
        application.setJob(job);
        application.setResume(resume);
        applications.save(application);
        record(application, null, candidate);
    }

    @Transactional
    public void withdraw(Long id, String email) {
        Application application = applications.findByIdAndCandidateEmail(id, email)
                .orElseThrow(ApplicationService::notFound);
        move(application, ApplicationStatus.WITHDRAWN, email);
    }

    /** Trả về id tin để quay lại đúng danh sách đơn. */
    @Transactional
    public Long changeStatus(Long id, String ownerEmail, ApplicationStatus next) {
        Application application = applications.findByIdAndJobCompanyOwnerEmail(id, ownerEmail)
                .orElseThrow(ApplicationService::notFound);
        // Rút đơn là quyền của ứng viên
        if (next == ApplicationStatus.WITHDRAWN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        move(application, next, ownerEmail);
        return application.getJob().getId();
    }

    private void move(Application application, ApplicationStatus next, String email) {
        ApplicationStatus old = application.getStatus();
        if (!old.canChangeTo(next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể chuyển trạng thái đơn");
        }
        application.setStatus(next);
        record(application, old, users.findByEmail(email).orElseThrow());
    }

    private void record(Application application, ApplicationStatus old, User by) {
        ApplicationHistory entry = new ApplicationHistory();
        entry.setApplication(application);
        entry.setOldStatus(old);
        entry.setNewStatus(application.getStatus());
        entry.setChangedBy(by);
        history.save(entry);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
