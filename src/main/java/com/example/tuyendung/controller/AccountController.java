package com.example.tuyendung.controller;

import com.example.tuyendung.dto.ProfileForm;
import com.example.tuyendung.service.AvatarService;
import com.example.tuyendung.service.UserService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AccountController {

    private final UserService userService;

    private final AvatarService avatarService;

    public AccountController(UserService userService, AvatarService avatarService) {
        this.userService = userService;
        this.avatarService = avatarService;
    }

    @GetMapping("/account")
    public String account(Principal principal, Model model) {
        model.addAttribute("user", userService.getByEmail(principal.getName()));
        return "account";
    }

    @PostMapping("/account")
    public String update(@Valid @ModelAttribute ProfileForm form, BindingResult result, Principal principal) {
        if (result.hasErrors()) {
            return "redirect:/account?invalid";
        }
        userService.updateProfile(principal.getName(), form);
        return "redirect:/account?saved";
    }

    @PostMapping("/account/avatar")
    public String avatar(@RequestParam MultipartFile file, Principal principal) {
        return avatarService.upload(principal.getName(), file)
                ? "redirect:/account?saved" : "redirect:/account?badImage";
    }

    @GetMapping("/avatars/{userId}")
    public ResponseEntity<Resource> image(@PathVariable Long userId, Principal principal) {
        Resource resource = avatarService.load(userId, principal == null ? null : principal.getName());
        MediaType type = resource.getFilename().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(type).body(resource);
    }

    @PostMapping("/account/password")
    public String password(@RequestParam String current, @RequestParam String password,
                           @RequestParam String confirm, Principal principal) {
        if (password.length() < 6 || password.length() > 50 || UserService.passwordTooLong(password)
                || !password.equals(confirm)) {
            return "redirect:/account?badPassword";
        }
        return userService.changePassword(principal.getName(), current, password)
                ? "redirect:/account?changed" : "redirect:/account?wrongPassword";
    }
}
