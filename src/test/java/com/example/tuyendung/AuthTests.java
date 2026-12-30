package com.example.tuyendung;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.tuyendung.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthTests {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private ResultActions register(String email, String role) throws Exception {
        return mvc.perform(post("/register").with(csrf())
                .param("fullName", "Người Thử")
                .param("email", email)
                .param("password", "matkhau123")
                .param("role", role));
    }

    @Test
    void publicPagesRender() throws Exception {
        for (String url : new String[] {"/", "/jobs", "/login", "/register", "/css/style.css"}) {
            mvc.perform(get(url)).andExpect(status().isOk());
        }
    }

    @Test
    void registerThenLogin() throws Exception {
        register("A@Example.com", "CANDIDATE").andExpect(redirectedUrl("/login?registered"));
        var saved = users.findByEmail("a@example.com").orElseThrow();
        assertNotEquals("matkhau123", saved.getPassword());
        mvc.perform(formLogin().user("a@EXAMPLE.com").password("matkhau123")).andExpect(authenticated());
        mvc.perform(formLogin().user("a@example.com").password("sai")).andExpect(unauthenticated());
    }

    @Test
    void disabledAccountCannotLogin() throws Exception {
        register("b@example.com", "EMPLOYER");
        users.findByEmail("b@example.com").orElseThrow().setEnabled(false);
        mvc.perform(formLogin().user("b@example.com").password("matkhau123")).andExpect(unauthenticated());
    }

    @Test
    void rejectsAdminRoleAndDuplicateEmail() throws Exception {
        register("c@example.com", "ADMIN").andExpect(status().isOk());
        assertEquals(false, users.existsByEmail("c@example.com"));
        register("d@example.com", "CANDIDATE");
        long count = users.count();
        register("D@example.com", "CANDIDATE").andExpect(status().isOk());
        assertEquals(count, users.count());
    }

    @Test
    void pagesAreRestrictedByRole() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin").with(user("x").roles("CANDIDATE"))).andExpect(status().isForbidden());
        mvc.perform(get("/employer").with(user("x").roles("CANDIDATE"))).andExpect(status().isForbidden());
        mvc.perform(get("/candidate/resumes").with(user("x").roles("CANDIDATE"))).andExpect(status().isOk());
        mvc.perform(get("/employer/company").with(user("x").roles("EMPLOYER"))).andExpect(status().isOk());
        mvc.perform(get("/admin").with(user("x").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void adminIsCreatedAtStartup() throws Exception {
        mvc.perform(formLogin().user("admin@tuyendung.local").password("admin-test-123"))
                .andExpect(authenticated().withRoles("ADMIN"));
    }
}
