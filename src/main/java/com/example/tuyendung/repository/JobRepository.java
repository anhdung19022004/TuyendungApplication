package com.example.tuyendung.repository;

import com.example.tuyendung.entity.Job;
import com.example.tuyendung.entity.JobStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByCompanyOwnerEmailOrderByIdDesc(String email);

    /** Dùng để chắc chắn nhà tuyển dụng chỉ sửa được tin của mình. */
    Optional<Job> findByIdAndCompanyOwnerEmail(Long id, String email);

    @EntityGraph(attributePaths = "company")
    List<Job> findByStatusOrderByIdAsc(JobStatus status);

    @Modifying
    @Transactional
    @Query("update Job j set j.views = j.views + 1 where j.id = :id")
    void addView(@Param("id") Long id);

    @EntityGraph(attributePaths = {"company", "company.owner"})
    Optional<Job> findWithCompanyById(Long id);

    @EntityGraph(attributePaths = {"company", "company.owner"})
    List<Job> findByStatusOrderByIdDesc(JobStatus status);
}
