package com.example.tuyendung;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.tuyendung.entity.Role;
import com.example.tuyendung.service.UserService;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account;MODE=PostgreSQL")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class AccountTests {

    @Autowired MockMvc mvc;
    @Autowired UserService userService;

    @Test
    void forgotAndResetPassword(CapturedOutput output) throws Exception {
        userService.create("Quên", "quen@example.com", "cu123456", Role.CANDIDATE);
        for (String email : new String[] {"khongco@example.com", "quen@example.com"}) {
            mvc.perform(post("/forgot-password").with(csrf()).param("email", email))
                    .andExpect(redirectedUrl("/forgot-password?sent"));
        }
        var links = Pattern.compile("token=([\\w-]+)").matcher(output.getOut());
        assertTrue(links.find());
        String token = links.group(1);

        mvc.perform(get("/reset-password").param("token", token))
                .andExpect(content().string(containsString("name=\"password\"")));
        mvc.perform(post("/reset-password").with(csrf()).param("token", token)
                        .param("password", "moi123456").param("confirm", "khac12345"))
                .andExpect(status().isOk());
        mvc.perform(post("/reset-password").with(csrf()).param("token", token)
                        .param("password", "moi123456").param("confirm", "moi123456"))
                .andExpect(redirectedUrl("/login?reset"));
        mvc.perform(formLogin().user("quen@example.com").password("moi123456")).andExpect(authenticated());
        mvc.perform(formLogin().user("quen@example.com").password("cu123456")).andExpect(unauthenticated());
        // Link chỉ dùng được một lần
        mvc.perform(get("/reset-password").param("token", token))
                .andExpect(content().string(containsString("Lấy link mới")));
    }

    @Test
    void adminLocksAndUnlocks() throws Exception {
        var victim = userService.create("Bị khóa", "khoa@example.com", "matkhau123", Role.CANDIDATE);
        var admin = user("admin@tuyendung.local").roles("ADMIN");
        mvc.perform(get("/admin/users").with(admin)).andExpect(content().string(containsString("khoa@example.com")));
        mvc.perform(post("/admin/users/" + victim.getId() + "/lock").with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(formLogin().user("khoa@example.com").password("matkhau123")).andExpect(unauthenticated());
        // Phiên đang đăng nhập cũng bị đá ra
        mvc.perform(get("/candidate").with(user("khoa@example.com").roles("CANDIDATE")))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(post("/admin/users/" + victim.getId() + "/unlock").with(admin).with(csrf()));
        mvc.perform(formLogin().user("khoa@example.com").password("matkhau123")).andExpect(authenticated());

        Long adminId = userService.findAll().stream().filter(u -> u.getRole() == Role.ADMIN).findFirst().orElseThrow().getId();
        mvc.perform(post("/admin/users/" + adminId + "/lock").with(admin).with(csrf())).andExpect(status().isConflict());
        assertEquals(true, userService.findAll().stream().allMatch(u -> u.isEnabled()));
    }
}
