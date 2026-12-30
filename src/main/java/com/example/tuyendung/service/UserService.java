package com.example.tuyendung.service;

import com.example.tuyendung.dto.ProfileForm;
import com.example.tuyendung.entity.Role;
import com.example.tuyendung.entity.User;
import com.example.tuyendung.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean passwordTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > 72;
    }

    public boolean emailExists(String email) {
        return users.existsByEmail(normalizeEmail(email));
    }

    public List<User> findAll() {
        return users.findAllByOrderByIdDesc();
    }

    /** Không khóa được quản trị viên, để tránh tự khóa hết đường vào. */
    @Transactional
    public void setEnabled(Long id, boolean enabled) {
        User user = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (user.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể khóa quản trị viên");
        }
        user.setEnabled(enabled);
    }

    public User getByEmail(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public void updateProfile(String email, ProfileForm form) {
        User user = getByEmail(email);
        user.setFullName(form.getFullName().trim());
        user.setPhone(form.getPhone());
        user.setBirthDate(form.getBirthDate());
        user.setGender(form.getGender());
        user.setAddress(form.getAddress());
        user.setEducation(form.getEducation());
        user.setExperience(form.getExperience());
        user.setAbout(form.getAbout());
    }

    /** Trả về false nếu mật khẩu hiện tại không đúng. */
    @Transactional
    public boolean changePassword(String email, String current, String next) {
        User user = getByEmail(email);
        if (!encoder.matches(current, user.getPassword())) {
            return false;
        }
        user.setPassword(encoder.encode(next));
        return true;
    }

    @Transactional
    public User create(String fullName, String email, String rawPassword, Role role) {
        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(normalizeEmail(email));
        user.setPassword(encoder.encode(rawPassword));
        user.setRole(role);
        return users.save(user);
    }
}
