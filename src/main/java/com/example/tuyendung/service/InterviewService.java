package com.example.tuyendung.service;

import com.example.tuyendung.entity.ApplicationStatus;
import com.example.tuyendung.entity.Interview;
import com.example.tuyendung.entity.InterviewResponse;
import com.example.tuyendung.repository.ApplicationRepository;
import com.example.tuyendung.repository.InterviewRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InterviewService {

    /** Giữ cả đơn đã có kết quả để ứng viên theo dõi; chỉ ẩn đơn đã rút. */
    private static final List<ApplicationStatus> VISIBLE = List.of(
            ApplicationStatus.REVIEWING, ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED);

    private final InterviewRepository interviews;
    private final ApplicationRepository applications;
    private final ApplicationService applicationService;

    public InterviewService(InterviewRepository interviews, ApplicationRepository applications,
                            ApplicationService applicationService) {
        this.interviews = interviews;
        this.applications = applications;
        this.applicationService = applicationService;
    }

    public List<Interview> findForCandidate(String email) {
        return interviews.findByApplicationCandidateEmailAndApplicationStatusInOrderByStartsAt(email, VISIBLE);
    }

    public List<Interview> findForEmployer(String email) {
        return interviews.findByApplicationJobCompanyOwnerEmailAndApplicationStatusInOrderByStartsAt(email, VISIBLE);
    }

    @Transactional
    public void schedule(Long applicationId, String ownerEmail, LocalDateTime startsAt, String place, String note) {
        var application = applications.findByIdAndJobCompanyOwnerEmail(applicationId, ownerEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (startsAt.isBefore(LocalDateTime.now()) || place.isBlank() || place.length() > 255 || note.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lịch hẹn không hợp lệ");
        }
        if (application.getStatus() == ApplicationStatus.SUBMITTED) {
            applicationService.changeStatus(applicationId, ownerEmail, ApplicationStatus.REVIEWING);
        } else if (application.getStatus() != ApplicationStatus.REVIEWING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn này đã kết thúc");
        }
        Interview interview = interviews.findByApplicationId(applicationId)
                .orElseGet(() -> new Interview(application));
        interview.schedule(startsAt, place.trim(), note.trim());
        interviews.save(interview);
    }

    @Transactional
    public void respond(Long id, String candidateEmail, boolean accept) {
        Interview interview = interviews.findByIdAndApplicationCandidateEmail(id, candidateEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (interview.getApplication().getStatus() != ApplicationStatus.REVIEWING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn này đã có kết quả");
        }
        interview.setResponse(accept ? InterviewResponse.CONFIRMED : InterviewResponse.DECLINED);
    }
}
