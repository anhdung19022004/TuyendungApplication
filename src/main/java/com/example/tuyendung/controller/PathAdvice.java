package com.example.tuyendung.controller;

import com.example.tuyendung.entity.User;
import com.example.tuyendung.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Cho thanh menu bên trái biết đang ở mục nào. */
@ControllerAdvice
public class PathAdvice {

    private final UserRepository users;

    public PathAdvice(UserRepository users) {
        this.users = users;
    }

    /** Người đang đăng nhập, để hiện ảnh đại diện trên thanh bên. */
    @ModelAttribute("me")
    public User me(Principal principal) {
        return principal == null ? null : users.findByEmail(principal.getName()).orElse(null);
    }

    @ModelAttribute("path")
    public String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
