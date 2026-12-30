package com.example.tuyendung.repository;

import com.example.tuyendung.entity.Application;
import com.example.tuyendung.entity.ApplicationStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByCandidateEmailAndJobId(String email, Long jobId);

    @EntityGraph(attributePaths = {"job", "job.company", "resume"})
    List<Application> findByCandidateEmailOrderByIdDesc(String email);

    @EntityGraph(attributePaths = {"candidate", "resume", "job"})
    List<Application> findByJobIdAndJobCompanyOwnerEmailOrderByIdDesc(Long jobId, String email);

    @EntityGraph(attributePaths = {"candidate", "resume", "job"})
    List<Application> findByJobCompanyOwnerEmailOrderByIdDesc(String email);

    boolean existsByCandidateIdAndJobCompanyOwnerEmailAndStatusNot(Long candidateId, String email,
                                                                  ApplicationStatus status);

    @Query("select a.job.id, count(a) from Application a "
            + "where a.status <> com.example.tuyendung.entity.ApplicationStatus.WITHDRAWN group by a.job.id")
    List<Object[]> countPerJob();

    Optional<Application> findByIdAndCandidateEmail(Long id, String email);

    Optional<Application> findByIdAndJobCompanyOwnerEmail(Long id, String email);

    /** Công ty chỉ xem được CV của đơn nộp vào tin mình và chưa rút. */
    boolean existsByResumeIdAndJobCompanyOwnerEmailAndStatusNot(Long resumeId, String email,
                                                                ApplicationStatus status);
}
