package com.example.tuyendung.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "interviews")
public class Interview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(unique = true)
    private Application application;
    @Column(nullable = false)
    private LocalDateTime startsAt;
    @Column(nullable = false)
    private String place;
    @Column(length = 1000)
    private String note;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private InterviewResponse response = InterviewResponse.PENDING;

    protected Interview() {
    }

    public Interview(Application application) {
        this.application = application;
    }

    /** Đặt hoặc đổi lịch thì ứng viên phải xác nhận lại. */
    public void schedule(LocalDateTime startsAt, String place, String note) {
        this.startsAt = startsAt;
        this.place = place;
        this.note = note;
        this.response = InterviewResponse.PENDING;
    }

    public Long getId() { return id; }
    public Application getApplication() { return application; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public String getPlace() { return place; }
    public String getNote() { return note; }
    public InterviewResponse getResponse() { return response; }
    public void setResponse(InterviewResponse response) { this.response = response; }
}
