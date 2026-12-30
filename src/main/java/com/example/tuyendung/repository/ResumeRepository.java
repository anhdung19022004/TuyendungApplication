package com.example.tuyendung.repository;

import com.example.tuyendung.entity.Resume;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findByCandidateEmailOrderByIdDesc(String email);

    Optional<Resume> findByIdAndCandidateEmail(Long id, String email);
}
