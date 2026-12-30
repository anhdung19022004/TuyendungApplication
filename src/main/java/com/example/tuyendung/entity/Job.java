package com.example.tuyendung.entity;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "jobs")
public class Job {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Company company;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false, length = 4000)
    private String description;
    @Column(length = 4000)
    private String requirements;
    private String skills;
    /** Điểm nhà tuyển dụng muốn làm nổi bật trên thẻ tin. */
    @Column(length = 120)
    private String highlight;
    private String category;
    private String location;
    private Long salaryMin;
    private Long salaryMax;
    private LocalDate deadline;
    private Instant createdAt = Instant.now();
    @Column(nullable = false)
    @ColumnDefault("0")
    private long views;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private JobStatus status = JobStatus.PENDING;

    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public Long getSalaryMin() { return salaryMin; }
    public void setSalaryMin(Long salaryMin) { this.salaryMin = salaryMin; }

    public Long getSalaryMax() { return salaryMax; }
    public void setSalaryMax(Long salaryMax) { this.salaryMax = salaryMax; }

    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }

    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }

    public Long getId() { return id; }

    public String getRequirements() { return requirements; }
    public void setRequirements(String requirements) { this.requirements = requirements; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public long getViews() { return views; }
    public void setViews(long views) { this.views = views; }

    public String getHighlight() { return highlight; }
    public void setHighlight(String highlight) { this.highlight = highlight; }

    public String getSalaryText() {
        if (salaryMin == null && salaryMax == null) {
            return "Thỏa thuận";
        }
        if (salaryMin == null) {
            return "Đến " + millions(salaryMax) + " triệu";
        }
        if (salaryMax == null) {
            return "Từ " + millions(salaryMin) + " triệu";
        }
        return millions(salaryMin) + " - " + millions(salaryMax) + " triệu";
    }

    private static String millions(long amount) {
        return java.math.BigDecimal.valueOf(amount).movePointLeft(6).stripTrailingZeros()
                .toPlainString().replace('.', ',');
    }

    /** Số ngày còn nhận hồ sơ, null nếu không giới hạn. */
    public Long getDaysLeft() {
        return deadline == null ? null
                : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), deadline);
    }

    public boolean isFresh() {
        return createdAt != null && createdAt.isAfter(Instant.now().minus(Duration.ofDays(3)));
    }

    public String getPostedAgo() {
        return createdAt == null ? "" : TimeAgo.of(createdAt);
    }
}
