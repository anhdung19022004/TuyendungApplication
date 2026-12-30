package com.example.tuyendung.repository;

import com.example.tuyendung.entity.SavedJob;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {

    Optional<SavedJob> findByCandidateEmailAndJobId(String email, Long jobId);

    @EntityGraph(attributePaths = {"job", "job.company"})
    List<SavedJob> findByCandidateEmailOrderByIdDesc(String email);
}
