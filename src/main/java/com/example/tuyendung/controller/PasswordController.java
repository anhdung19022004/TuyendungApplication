package com.example.tuyendung.controller;

import com.example.tuyendung.service.PasswordResetService;
import com.example.tuyendung.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PasswordController {

    private final PasswordResetService resetService;

    public PasswordController(PasswordResetService resetService) {
        this.resetService = resetService;
    }

    @GetMapping("/forgot-password")
    public String forgotForm() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgot(@RequestParam String email) {
        resetService.request(email);
        return "redirect:/forgot-password?sent";
    }

    @GetMapping("/reset-password")
    public String resetForm(@RequestParam String token, Model model) {
        model.addAttribute("token", token);
        model.addAttribute("valid", resetService.isValid(token));
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String reset(@RequestParam String token, @RequestParam String password,
                        @RequestParam String confirm, Model model) {
        String error = null;
        if (password.length() < 6 || password.length() > 50 || UserService.passwordTooLong(password)) {
            error = "Mật khẩu từ 6 đến 50 ký tự";
        } else if (!password.equals(confirm)) {
            error = "Hai lần nhập không giống nhau";
        }
        if (error != null) {
            model.addAttribute("error", error);
            return resetForm(token, model);
        }
        if (!resetService.reset(token, password)) {
            return resetForm(token, model);
        }
        return "redirect:/login?reset";
    }
}
