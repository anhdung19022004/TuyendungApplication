package com.example.tuyendung.service;

import com.example.tuyendung.entity.PasswordResetToken;
import com.example.tuyendung.entity.User;
import com.example.tuyendung.repository.PasswordResetTokenRepository;
import com.example.tuyendung.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final Duration LIFETIME = Duration.ofMinutes(30);

    private final PasswordResetTokenRepository tokens;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String baseUrl;
    private final String from;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(PasswordResetTokenRepository tokens, UserRepository users,
                                PasswordEncoder encoder, ObjectProvider<JavaMailSender> mailSender,
                                @Value("${app.base-url}") String baseUrl,
                                @Value("${spring.mail.username:}") String from) {
        this.tokens = tokens;
        this.users = users;
        this.encoder = encoder;
        this.mailSender = mailSender;
        this.baseUrl = baseUrl;
        this.from = from;
    }

    /** Email không tồn tại thì lặng lẽ bỏ qua, để không lộ ai đã đăng ký. */
    @Transactional
    public void request(String email) {
        users.findByEmail(UserService.normalizeEmail(email))
                .filter(User::isEnabled)
                .ifPresent(user -> {
                    byte[] bytes = new byte[32];
                    random.nextBytes(bytes);
                    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                    tokens.deleteByUser(user);
                    tokens.save(new PasswordResetToken(user, hash(token), Instant.now().plus(LIFETIME)));
                    send(user.getEmail(), baseUrl + "/reset-password?token=" + token);
                });
    }

    public boolean isValid(String token) {
        return tokens.findByTokenHash(hash(token))
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
                .isPresent();
    }

    /** Trả về false nếu link sai, hết hạn hoặc đã dùng. */
    @Transactional
    public boolean reset(String token, String newPassword) {
        var found = tokens.findByTokenHash(hash(token))
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()));
        if (found.isEmpty()) {
            return false;
        }
        User user = found.get().getUser();
        user.setPassword(encoder.encode(newPassword));
        tokens.deleteByUser(user);
        return true;
    }

    private void send(String to, String link) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            // Chưa cấu hình email: in ra console để chạy thử trên máy
            log.info("Link đặt lại mật khẩu cho {}: {}", to, link);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject("Đặt lại mật khẩu");
        message.setText("Mở link sau để đặt mật khẩu mới (hết hạn sau 30 phút):\n" + link);
        try {
            sender.send(message);
        } catch (MailException e) {
            log.error("Không gửi được email đặt lại mật khẩu", e);
        }
    }

    private static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
