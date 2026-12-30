package com.example.tuyendung.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Câu hỏi của ứng viên ở một tin, hoặc câu trả lời của công ty (khi có parent). */
@Entity
@Table(name = "comments")
public class Comment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Job job;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User author;
    @ManyToOne(fetch = FetchType.LAZY)
    private Comment parent;
    @Column(nullable = false, length = 1000)
    private String content;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Comment() {
    }

    public Comment(Job job, User author, Comment parent, String content) {
        this.job = job;
        this.author = author;
        this.parent = parent;
        this.content = content;
    }

    public Long getId() { return id; }
    public Job getJob() { return job; }
    public User getAuthor() { return author; }
    public Comment getParent() { return parent; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public String getPostedAgo() { return TimeAgo.of(createdAt); }
}
