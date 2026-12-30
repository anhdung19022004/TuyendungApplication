package com.example.tuyendung.service;

import com.example.tuyendung.entity.Job;
import com.example.tuyendung.entity.SavedJob;
import com.example.tuyendung.repository.SavedJobRepository;
import com.example.tuyendung.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SavedJobService {

    private final SavedJobRepository saved;
    private final UserRepository users;
    private final JobService jobService;

    public SavedJobService(SavedJobRepository saved, UserRepository users, JobService jobService) {
        this.saved = saved;
        this.users = users;
        this.jobService = jobService;
    }

    public List<Job> findByCandidate(String email) {
        return saved.findByCandidateEmailOrderByIdDesc(email).stream().map(SavedJob::getJob).toList();
    }

    public boolean isSaved(String email, Long jobId) {
        return saved.findByCandidateEmailAndJobId(email, jobId).isPresent();
    }

    /** Bấm lần nữa thì bỏ lưu. */
    @Transactional
    public void toggle(String email, Long jobId) {
        saved.findByCandidateEmailAndJobId(email, jobId).ifPresentOrElse(saved::delete,
                () -> saved.save(new SavedJob(users.findByEmail(email).orElseThrow(), jobService.getPublic(jobId))));
    }
}
