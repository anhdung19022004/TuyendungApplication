package com.example.tuyendung.repository;

import com.example.tuyendung.entity.Comment;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @EntityGraph(attributePaths = {"author", "parent"})
    List<Comment> findByJobIdOrderByCreatedAt(Long jobId);

    @EntityGraph(attributePaths = {"author", "parent", "job"})
    List<Comment> findByJobCompanyOwnerEmailOrderByCreatedAt(String email);

    List<Comment> findByParentId(Long parentId);
}
