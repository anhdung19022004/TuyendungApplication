package com.example.tuyendung.controller;

import com.example.tuyendung.service.CommentService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping("/jobs/{jobId}/comments")
    public String add(@PathVariable Long jobId, @RequestParam String content,
                      @RequestParam(required = false) Long parentId, Principal principal) {
        commentService.add(jobId, principal.getName(), content, parentId);
        return "redirect:/jobs/" + jobId + "#hoi-dap";
    }

    @PostMapping("/comments/{id}/delete")
    public String delete(@PathVariable Long id, Principal principal) {
        return "redirect:/jobs/" + commentService.delete(id, principal.getName()) + "#hoi-dap";
    }
}
