package com.example.tuyendung.service;

import com.example.tuyendung.entity.Comment;
import com.example.tuyendung.entity.Role;
import com.example.tuyendung.entity.User;
import com.example.tuyendung.repository.CommentRepository;
import com.example.tuyendung.repository.UserRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CommentService {

    /** Một câu hỏi kèm các câu trả lời của công ty. */
    public record Thread(Comment question, List<Comment> replies) {
    }

    private final CommentRepository comments;
    private final UserRepository users;
    private final JobService jobService;

    public CommentService(CommentRepository comments, UserRepository users, JobService jobService) {
        this.comments = comments;
        this.users = users;
        this.jobService = jobService;
    }

    public List<Thread> findForJob(Long jobId) {
        return threads(comments.findByJobIdOrderByCreatedAt(jobId));
    }

    /** Câu chưa trả lời được xếp lên đầu. */
    public List<Thread> findForEmployer(String email) {
        return threads(comments.findByJobCompanyOwnerEmailOrderByCreatedAt(email)).stream()
                .sorted((a, b) -> Boolean.compare(!a.replies().isEmpty(), !b.replies().isEmpty()))
                .toList();
    }

    private static List<Thread> threads(List<Comment> all) {
        List<Comment> visible = all.stream().filter(c -> c.getAuthor().isEnabled()).toList();
        return visible.stream()
                .filter(c -> c.getParent() == null)
                .map(q -> new Thread(q, visible.stream()
                        .filter(c -> c.getParent() != null && c.getParent().getId().equals(q.getId()))
                        .toList()))
                .toList();
    }

    /** Ứng viên đặt câu hỏi (parentId trống); chỉ công ty đăng tin được trả lời. */
    @Transactional
    public void add(Long jobId, String email, String content, Long parentId) {
        String text = content.trim();
        if (text.isEmpty() || text.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nội dung từ 1 đến 1000 ký tự");
        }
        var job = jobService.getPublic(jobId);
        User author = users.findByEmail(email).orElseThrow();
        Comment parent = null;
        if (parentId == null) {
            if (author.getRole() != Role.CANDIDATE) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
        } else {
            if (!job.getCompany().getOwner().getId().equals(author.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            parent = comments.findById(parentId)
                    .filter(c -> c.getParent() == null && c.getJob().getId().equals(jobId))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        }
        comments.save(new Comment(job, author, parent, text));
    }

    /** Người viết hoặc quản trị viên được xóa. Trả về id tin. */
    @Transactional
    public Long delete(Long id, String email) {
        Comment comment = comments.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        User user = users.findByEmail(email).orElseThrow();
        if (user.getRole() != Role.ADMIN && !comment.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        Long jobId = comment.getJob().getId();
        comments.deleteAll(comments.findByParentId(id));
        comments.delete(comment);
        return jobId;
    }
}
