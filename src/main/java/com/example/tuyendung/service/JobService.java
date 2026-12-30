package com.example.tuyendung.service;

import com.example.tuyendung.dto.JobForm;
import com.example.tuyendung.entity.Company;
import com.example.tuyendung.entity.Job;
import com.example.tuyendung.entity.JobStatus;
import com.example.tuyendung.repository.JobRepository;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class JobService {

    private static final Locale VI = Locale.forLanguageTag("vi");

    private final JobRepository jobs;

    public JobService(JobRepository jobs) {
        this.jobs = jobs;
    }

    public List<Job> findByOwner(String email) {
        return jobs.findByCompanyOwnerEmailOrderByIdDesc(email);
    }

    public List<Job> findPending() {
        return jobs.findByStatusOrderByIdAsc(JobStatus.PENDING);
    }

    /** Tin đang mở và còn hạn. Tiêu chí để trống thì không lọc. */
    public List<Job> search(String keyword, String category, List<String> skills, String location) {
        String word = keyword.trim().toLowerCase(VI);
        LocalDate today = LocalDate.now();
        return jobs.findByStatusOrderByIdDesc(JobStatus.OPEN).stream()
                .filter(job -> job.getDeadline() == null || !job.getDeadline().isBefore(today))
                .filter(job -> job.getCompany().getOwner().isEnabled())
                .filter(job -> category.isEmpty() || category.equals(job.getCategory()))
                .filter(job -> location.isEmpty() || location.equals(job.getLocation()))
                // Chỉ cần khớp một trong các kỹ năng đã chọn
                .filter(job -> skills.isEmpty() || skillsOf(job).stream().anyMatch(skills::contains))
                .filter(job -> (job.getTitle() + " " + job.getCompany().getName()).toLowerCase(VI).contains(word))
                .sorted(Comparator.comparing(Job::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public void addView(Long id) {
        jobs.addView(id);
    }

    public static List<String> skillsOf(Job job) {
        return job.getSkills() == null || job.getSkills().isBlank()
                ? List.of() : List.of(job.getSkills().split("\\s*,\\s*"));
    }

    public Job getPublic(Long id) {
        return jobs.findWithCompanyById(id)
                .filter(job -> job.getStatus() == JobStatus.OPEN
                        && job.getCompany().getOwner().isEnabled()
                        && (job.getDeadline() == null || !job.getDeadline().isBefore(LocalDate.now())))
                .orElseThrow(JobService::notFound);
    }

    public Job getForReview(Long id) {
        return jobs.findWithCompanyById(id).orElseThrow(JobService::notFound);
    }

    public Job getOwned(Long id, String email) {
        return jobs.findByIdAndCompanyOwnerEmail(id, email).orElseThrow(JobService::notFound);
    }

    @Transactional
    public void create(Company company, JobForm form) {
        Job job = new Job();
        job.setCompany(company);
        apply(job, form);
        jobs.save(job);
    }

    /** Sửa tin thì phải duyệt lại. */
    @Transactional
    public void update(Long id, String email, JobForm form) {
        Job job = getOwned(id, email);
        apply(job, form);
        job.setStatus(JobStatus.PENDING);
    }

    @Transactional
    public void close(Long id, String email) {
        getOwned(id, email).setStatus(JobStatus.CLOSED);
    }

    /** Quản trị viên chỉ duyệt hoặc từ chối được tin đang chờ. */
    @Transactional
    public void review(Long id, boolean approve) {
        Job job = getForReview(id);
        if (job.getStatus() != JobStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tin không còn chờ duyệt");
        }
        job.setStatus(approve ? JobStatus.OPEN : JobStatus.REJECTED);
    }

    private static void apply(Job job, JobForm form) {
        job.setTitle(form.getTitle().trim());
        job.setDescription(form.getDescription());
        job.setHighlight(form.getHighlight() == null || form.getHighlight().isBlank() ? null : form.getHighlight().trim());
        job.setRequirements(form.getRequirements());
        job.setSkills(String.join(", ", form.getSkills()));
        job.setCategory(form.getCategory());
        job.setLocation(form.getLocation());
        job.setSalaryMin(form.getSalaryMin());
        job.setSalaryMax(form.getSalaryMax());
        job.setDeadline(form.getDeadline());
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
