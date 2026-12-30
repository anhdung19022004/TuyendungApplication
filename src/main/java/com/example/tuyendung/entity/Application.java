package com.example.tuyendung.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "applications",
        uniqueConstraints = @UniqueConstraint(columnNames = {"candidate_id", "job_id"}))
public class Application {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User candidate;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Job job;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Resume resume;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;
    @Column(nullable = false)
    private Instant appliedAt = Instant.now();
    @Version
    private long version;

    public Long getId() { return id; }

    public User getCandidate() { return candidate; }
    public void setCandidate(User candidate) { this.candidate = candidate; }

    public Job getJob() { return job; }
    public void setJob(Job job) { this.job = job; }

    public Resume getResume() { return resume; }
    public void setResume(Resume resume) { this.resume = resume; }

    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }

    public Instant getAppliedAt() { return appliedAt; }
    public void setAppliedAt(Instant appliedAt) { this.appliedAt = appliedAt; }
}
