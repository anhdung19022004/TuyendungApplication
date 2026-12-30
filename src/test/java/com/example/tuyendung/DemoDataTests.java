package com.example.tuyendung;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.tuyendung.repository.CommentRepository;
import com.example.tuyendung.service.ApplicationService;
import com.example.tuyendung.service.JobService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:demo;MODE=PostgreSQL", "app.seed-demo=true"})
@AutoConfigureMockMvc
class DemoDataTests {

    @Autowired MockMvc mvc;
    @Autowired JobService jobService;
    @Autowired ApplicationService applicationService;
    @Autowired CommentRepository comments;

    @Test
    void seedsCompaniesAndActivity() throws Exception {
        var jobs = jobService.search("", "", List.of(), "");
        assertEquals(60, jobs.size());
        assertEquals(30, jobs.stream().map(job -> job.getCompany().getId()).distinct().count());
        assertTrue(comments.count() > 60);
        assertTrue(!applicationService.countPerJob().isEmpty());

        String url = "/jobs/" + jobs.getFirst().getId();
        var seeker = user("ungvien1@demo.local").roles("CANDIDATE");
        var stranger = user("ungvien2@demo.local").roles("CANDIDATE");
        mvc.perform(get("/")).andExpect(content().string(containsString("Nhà tuyển dụng đang tuyển")));
        mvc.perform(get("/jobs")).andExpect(status().isOk());
        mvc.perform(get(url)).andExpect(content().string(containsString("Hỏi đáp")));
        mvc.perform(post(url + "/comments").with(seeker).with(csrf()).param("content", "<script>hỏi thử</script>"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get(url).with(seeker)).andExpect(content().string(containsString("&lt;script&gt;hỏi thử")));
        Long id = comments.findAll().getLast().getId();

        // Ứng viên khác không xóa được, công ty khác không trả lời được
        mvc.perform(post("/comments/" + id + "/delete").with(stranger).with(csrf())).andExpect(status().isForbidden());
        String owner = jobService.getPublic(jobs.getFirst().getId()).getCompany().getOwner().getEmail();
        String otherOwner = owner.equals("congty1@demo.local") ? "congty2@demo.local" : "congty1@demo.local";
        mvc.perform(post(url + "/comments").with(user(otherOwner).roles("EMPLOYER")).with(csrf())
                .param("content", "x").param("parentId", id.toString())).andExpect(status().isForbidden());
        var boss = user(owner).roles("EMPLOYER");
        mvc.perform(post(url + "/comments").with(boss).with(csrf())
                .param("content", "Trả lời thử").param("parentId", id.toString())).andExpect(status().is3xxRedirection());
        mvc.perform(get("/employer/questions").with(boss)).andExpect(content().string(containsString("Trả lời thử")));
        mvc.perform(get("/employer").with(boss)).andExpect(status().isOk());
        mvc.perform(post("/comments/" + id + "/delete").with(seeker).with(csrf())).andExpect(status().is3xxRedirection());
    }
}
