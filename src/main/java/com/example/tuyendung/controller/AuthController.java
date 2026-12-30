package com.example.tuyendung.controller;

import com.example.tuyendung.dto.RegisterForm;
import com.example.tuyendung.entity.Role;
import com.example.tuyendung.service.UserService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(@RequestParam(required = false) String role, Model model) {
        RegisterForm form = new RegisterForm();
        if ("EMPLOYER".equals(role)) {
            form.setRole(Role.EMPLOYER);
        }
        model.addAttribute("form", form);
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result) {
        // Không cho tự đăng ký làm quản trị viên, kể cả khi sửa request
        if (form.getRole() == Role.ADMIN) {
            result.rejectValue("role", "invalid", "Loại tài khoản không hợp lệ");
        }
        if (form.getPassword() != null && UserService.passwordTooLong(form.getPassword())) {
            result.rejectValue("password", "tooLong", "Mật khẩu quá dài");
        }
        if (!result.hasFieldErrors("email") && userService.emailExists(form.getEmail())) {
            result.rejectValue("email", "exists", "Email này đã được đăng ký");
        }
        if (result.hasErrors()) {
            return "register";
        }
        try {
            userService.create(form.getFullName(), form.getEmail(), form.getPassword(), form.getRole());
        } catch (DataIntegrityViolationException e) {
            result.rejectValue("email", "exists", "Email này đã được đăng ký");
            return "register";
        }
        return "redirect:/login?registered";
    }
}
