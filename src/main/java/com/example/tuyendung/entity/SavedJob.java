package com.example.tuyendung.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "saved_jobs",
        uniqueConstraints = @UniqueConstraint(columnNames = {"candidate_id", "job_id"}))
public class SavedJob {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User candidate;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Job job;

    protected SavedJob() {
    }

    public SavedJob(User candidate, Job job) {
        this.candidate = candidate;
        this.job = job;
    }

    public Job getJob() { return job; }
}
