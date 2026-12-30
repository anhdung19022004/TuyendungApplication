package com.example.tuyendung.config;

import com.example.tuyendung.entity.Role;
import com.example.tuyendung.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Tạo tài khoản quản trị khi khởi động nếu có đặt ADMIN_PASSWORD. */
@Component
public class AdminInitializer implements ApplicationRunner {

    private final UserService userService;
    private final String email;
    private final String password;

    public AdminInitializer(UserService userService,
                            @Value("${app.admin.email}") String email,
                            @Value("${app.admin.password}") String password) {
        this.userService = userService;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!password.isBlank() && !userService.emailExists(email)) {
            userService.create("Quản trị viên", email, password, Role.ADMIN);
        }
    }
}
