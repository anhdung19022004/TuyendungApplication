package com.example.tuyendung.repository;

import com.example.tuyendung.entity.ApplicationStatus;
import com.example.tuyendung.entity.Interview;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    Optional<Interview> findByApplicationId(Long applicationId);

    Optional<Interview> findByIdAndApplicationCandidateEmail(Long id, String email);

    @EntityGraph(attributePaths = {"application", "application.job", "application.job.company"})
    List<Interview> findByApplicationCandidateEmailAndApplicationStatusInOrderByStartsAt(
            String email, Collection<ApplicationStatus> statuses);

    @EntityGraph(attributePaths = {"application", "application.job", "application.candidate"})
    List<Interview> findByApplicationJobCompanyOwnerEmailAndApplicationStatusInOrderByStartsAt(
            String email, Collection<ApplicationStatus> statuses);
}
