package com.example.tuyendung.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "application_history")
public class ApplicationHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Application application;
    @Enumerated(EnumType.STRING)
    private ApplicationStatus oldStatus;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ApplicationStatus newStatus;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User changedBy;
    private String note;
    @Column(nullable = false)
    private Instant changedAt = Instant.now();

    public Application getApplication() { return application; }
    public void setApplication(Application application) { this.application = application; }

    public ApplicationStatus getOldStatus() { return oldStatus; }
    public void setOldStatus(ApplicationStatus oldStatus) { this.oldStatus = oldStatus; }

    public ApplicationStatus getNewStatus() { return newStatus; }
    public void setNewStatus(ApplicationStatus newStatus) { this.newStatus = newStatus; }

    public User getChangedBy() { return changedBy; }
    public void setChangedBy(User changedBy) { this.changedBy = changedBy; }
}
