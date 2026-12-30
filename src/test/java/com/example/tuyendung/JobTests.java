package com.example.tuyendung;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.tuyendung.entity.Job;
import com.example.tuyendung.entity.JobStatus;
import com.example.tuyendung.entity.Role;
import com.example.tuyendung.repository.ApplicationRepository;
import com.example.tuyendung.repository.CompanyImageRepository;
import com.example.tuyendung.repository.ResumeRepository;
import com.example.tuyendung.repository.InterviewRepository;
import com.example.tuyendung.repository.JobRepository;
import com.example.tuyendung.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

// Không dùng @Transactional để giống lúc chạy thật (open-in-view=false)
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:jobs;MODE=PostgreSQL")
@AutoConfigureMockMvc
class JobTests {

    @Autowired MockMvc mvc;
    @Autowired UserService userService;
    @Autowired JobRepository jobs;
    @Autowired InterviewRepository interviews;
    @Autowired ResumeRepository resumes;
    @Autowired ApplicationRepository applications;
    @Autowired CompanyImageRepository images;

    private final RequestPostProcessor boss = user("boss@example.com").roles("EMPLOYER");
    private final RequestPostProcessor other = user("other@example.com").roles("EMPLOYER");
    private final RequestPostProcessor admin = user("admin").roles("ADMIN");

    @BeforeEach
    void setUp() {
        for (String email : new String[] {"boss@example.com", "other@example.com"}) {
            if (!userService.emailExists(email)) {
                userService.create("Chủ", email, "matkhau123", Role.EMPLOYER);
            }
        }
    }

    private static MockHttpServletRequestBuilder jobPost(String url, String title) {
        return post(url).with(csrf()).param("title", title).param("description", "Mô tả").param("requirements", "Chăm chỉ")
                .param("location", "Hà Nội").param("category", "Lập trình viên")
                .param("skills", "Java", "SQL").param("salaryMin", "1000000").param("salaryMax", "2000000")
                .param("deadline", "2099-01-01");
    }

    private void applyFlow(Job job) throws Exception {
        if (!userService.emailExists("uv@example.com")) {
            userService.create("Ứng Viên", "uv@example.com", "matkhau123", Role.CANDIDATE);
        }
        var seeker = user("uv@example.com").roles("CANDIDATE");
        mvc.perform(get("/jobs/" + job.getId())).andExpect(content().string(containsString("Đăng nhập để ứng tuyển")));
        mvc.perform(multipart("/candidate/resumes")
                        .file(new MockMultipartFile("file", "cv.pdf", "application/pdf", "<html>".getBytes()))
                        .with(seeker).with(csrf()))
                .andExpect(flash().attributeExists("resumeError"));
        mvc.perform(multipart("/candidate/resumes")
                        .file(new MockMultipartFile("file", "cv.pdf", "application/pdf", "%PDF-1.7".getBytes()))
                        .with(seeker).with(csrf()))
                .andExpect(flash().attributeCount(0));
        Long cv = resumes.findAll().getFirst().getId();

        // Nhận thêm Word và ảnh; từ chối file giả hoặc đuôi lạ
        var zipped = new java.io.ByteArrayOutputStream();
        try (var zip = new java.util.zip.ZipOutputStream(zipped)) {
            zip.putNextEntry(new java.util.zip.ZipEntry("word/document.xml"));
        }
        byte[] png = {(byte) 0x89, 'P', 'N', 'G'};
        for (var good : new MockMultipartFile[] {
                new MockMultipartFile("file", "cv.DOCX", null, zipped.toByteArray()),
                new MockMultipartFile("file", "cv.png", null, png)}) {
            mvc.perform(multipart("/candidate/resumes").file(good).with(seeker).with(csrf()))
                    .andExpect(flash().attributeCount(0));
        }
        for (var bad : new MockMultipartFile[] {
                new MockMultipartFile("file", "cv.pdf", null, png),
                new MockMultipartFile("file", "cv.exe", null, "%PDF-1.7".getBytes()),
                new MockMultipartFile("file", "cv.docx", null, "PK".getBytes())}) {
            mvc.perform(multipart("/candidate/resumes").file(bad).with(seeker).with(csrf()))
                    .andExpect(flash().attributeExists("resumeError"));
        }
        mvc.perform(get("/jobs/" + job.getId()).with(seeker)).andExpect(content().string(containsString("cv.pdf")));
        // Công ty chưa nhận đơn thì không xem được CV
        mvc.perform(get("/resumes/" + cv).with(boss)).andExpect(status().isNotFound());
        String apply = "/candidate/jobs/" + job.getId() + "/apply";
        mvc.perform(post(apply).with(seeker).with(csrf()).param("resumeId", cv.toString()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post(apply).with(seeker).with(csrf()).param("resumeId", cv.toString()))
                .andExpect(status().isConflict());
        mvc.perform(get("/candidate/applications").with(seeker)).andExpect(content().string(containsString("Chưa phản hồi")));
        mvc.perform(get("/jobs/" + job.getId()).with(seeker)).andExpect(content().string(containsString("Bạn đã ứng tuyển")));
        mvc.perform(get("/employer/jobs/" + job.getId() + "/applications").with(boss))
                .andExpect(content().string(containsString("Xem xét")));
        mvc.perform(get("/employer/jobs/" + job.getId() + "/applications").with(other))
                .andExpect(status().isNotFound());
        mvc.perform(get("/resumes/" + cv).with(boss)).andExpect(status().isOk());
        mvc.perform(get("/resumes/" + cv).with(other)).andExpect(status().isNotFound());

        Long id = applications.findAll().getFirst().getId();
        String change = "/employer/applications/" + id + "/status";
        mvc.perform(post(change).with(other).with(csrf()).param("status", "REVIEWING")).andExpect(status().isNotFound());
        mvc.perform(post(change).with(boss).with(csrf()).param("status", "ACCEPTED")).andExpect(status().isConflict());
        mvc.perform(post(change).with(boss).with(csrf()).param("status", "REVIEWING"))
                .andExpect(status().is3xxRedirection());
        // Lịch phỏng vấn
        String schedule = "/employer/applications/" + id + "/interview";
        mvc.perform(post(schedule).with(other).with(csrf()).param("startsAt", "2099-01-01T09:00").param("place", "Tầng 1"))
                .andExpect(status().isNotFound());
        mvc.perform(post(schedule).with(boss).with(csrf()).param("startsAt", "2000-01-01T09:00").param("place", "Tầng 1"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(schedule).with(boss).with(csrf()).param("startsAt", "2099-01-01T09:00").param("place", "Tầng 1"))
                .andExpect(status().is3xxRedirection());
        Long interview = interviews.findAll().getFirst().getId();
        mvc.perform(post("/candidate/interviews/" + interview + "/respond").with(seeker).with(csrf()).param("accept", "true"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/employer/interviews").with(boss)).andExpect(content().string(containsString("Đã xác nhận")));
        mvc.perform(get("/candidate/interviews").with(seeker)).andExpect(content().string(containsString("Tầng 1")));

        // Lưu tin, rồi mở hết các trang để chắc chắn không lỗi giao diện
        mvc.perform(post("/candidate/saved/" + job.getId()).with(seeker).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/candidate/saved").with(seeker)).andExpect(content().string(containsString("Lập trình Java")));
        for (String url : new String[] {"/candidate", "/candidate/resumes", "/account", "/jobs/" + job.getId()}) {
            mvc.perform(get(url).with(seeker)).andExpect(status().isOk());
        }
        for (String url : new String[] {"/employer", "/employer/candidates/pending", "/employer/candidates/accepted",
                "/employer/candidates/rejected", "/employer/company", "/employer/jobs/new", "/account"}) {
            mvc.perform(get(url).with(boss)).andExpect(status().isOk());
        }
        mvc.perform(get("/employer/candidates/pending").with(boss)).andExpect(content().string(containsString("Ứng Viên")));
        mvc.perform(get("/employer/candidates/pending").with(other))
                .andExpect(content().string(not(containsString("uv@example.com"))));

        // Thông tin cá nhân và ảnh đại diện
        mvc.perform(post("/account").with(seeker).with(csrf()).param("fullName", "Ứng Viên").param("phone", "0900000000")
                        .param("gender", "Nữ").param("birthDate", "2000-05-20").param("education", "Đại học Mẫu"))
                .andExpect(redirectedUrl("/account?saved"));
        byte[] face = {(byte) 0x89, 'P', 'N', 'G', 7};
        mvc.perform(multipart("/account/avatar").file(new MockMultipartFile("file", "a.png", null, face))
                .with(seeker).with(csrf())).andExpect(redirectedUrl("/account?saved"));
        mvc.perform(multipart("/account/avatar").file(new MockMultipartFile("file", "a.png", null, "<svg>".getBytes()))
                .with(seeker).with(csrf())).andExpect(redirectedUrl("/account?badImage"));
        Long seekerId = userService.getByEmail("uv@example.com").getId();
        mvc.perform(get("/avatars/" + seekerId).with(boss)).andExpect(content().bytes(face));
        mvc.perform(get("/avatars/" + seekerId).with(other)).andExpect(status().isNotFound());
        mvc.perform(get("/avatars/" + seekerId)).andExpect(status().isNotFound());
        mvc.perform(get("/employer/candidates/pending").with(boss))
                .andExpect(content().string(containsString("Đại học Mẫu")))
                .andExpect(content().string(containsString("20/05/2000")));
        mvc.perform(get("/account").with(seeker)).andExpect(content().string(containsString("Đại học Mẫu")));

        // Logo công ty thì ai cũng xem được
        mvc.perform(multipart("/account/avatar").file(new MockMultipartFile("file", "logo.png", null, face))
                .with(boss).with(csrf())).andExpect(redirectedUrl("/account?saved"));
        Long bossId = userService.getByEmail("boss@example.com").getId();
        mvc.perform(get("/avatars/" + bossId)).andExpect(status().isOk());
        mvc.perform(get("/jobs")).andExpect(content().string(containsString("/avatars/" + bossId)));
        mvc.perform(get("/jobs/" + job.getId())).andExpect(content().string(containsString("/avatars/" + bossId)));

        // Công ty trả kết quả sau phỏng vấn, ứng viên theo dõi được
        mvc.perform(get("/candidate/applications").with(seeker)).andExpect(content().string(containsString("Đang chờ duyệt")));
        mvc.perform(post(change).with(boss).with(csrf()).param("status", "REJECTED"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/candidate/interviews").with(seeker))
                .andExpect(content().string(containsString("Từ chối")))
                .andExpect(content().string(not(containsString("Xác nhận tham gia"))));
        mvc.perform(get("/employer/interviews").with(boss)).andExpect(status().isOk());
        mvc.perform(post("/candidate/interviews/" + interview + "/respond").with(seeker).with(csrf()).param("accept", "true"))
                .andExpect(status().isConflict());
    }

    @Test
    void postReviewSearchAndClose() throws Exception {
        mvc.perform(post("/employer/company").with(boss).with(csrf()).param("name", "Công ty A"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(jobPost("/employer/jobs/new", "Lập trình Java").with(boss))
                .andExpect(status().is3xxRedirection());
        Job job = jobs.findAll().getFirst();
        String url = "/jobs/" + job.getId();

        // Chưa duyệt thì khách không thấy
        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(get("/jobs")).andExpect(content().string(not(containsString("Lập trình Java"))));
        mvc.perform(get("/admin").with(admin)).andExpect(content().string(containsString("Công ty A")));
        mvc.perform(get("/admin/jobs/" + job.getId()).with(admin)).andExpect(status().isOk());
        mvc.perform(post("/admin/jobs/" + job.getId() + "/approve").with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get(url)).andExpect(content().string(containsString(job.getSalaryText())));
        mvc.perform(get("/jobs").param("keyword", "java").param("location", "Hà Nội").param("category", "Lập trình viên").param("skill", "SQL"))
                .andExpect(content().string(containsString("Lập trình Java")));
        mvc.perform(get("/jobs").param("keyword", "python"))
                .andExpect(content().string(not(containsString("Lập trình Java"))));
        mvc.perform(get("/employer/jobs").with(boss)).andExpect(content().string(containsString("Đang mở")));

        mvc.perform(get("/jobs").param("skill", "Python"))
                .andExpect(content().string(not(containsString("Lập trình Java"))));
        mvc.perform(get("/jobs").param("location", "Đà Nẵng"))
                .andExpect(content().string(not(containsString("Lập trình Java"))));

        // Khách thấy trang giới thiệu, không thấy ô tìm việc
        mvc.perform(get("/")).andExpect(content().string(containsString("Kết nối đúng người")))
                .andExpect(content().string(not(containsString("name=\"keyword\""))));
        mvc.perform(get("/register").param("role", "EMPLOYER")).andExpect(status().isOk());

        applyFlow(job);

        // Nhà tuyển dụng không thấy trang tìm việc
        mvc.perform(get("/").with(boss)).andExpect(redirectedUrl("/employer"));

        // Ảnh công ty: chỉ nhận ảnh thật, chỉ chủ công ty được xóa
        mvc.perform(multipart("/employer/company/images")
                        .file(new MockMultipartFile("files", "a.png", "image/png", "<html>".getBytes()))
                        .with(boss).with(csrf()))
                .andExpect(flash().attributeExists("imageError"));
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 1, 2};
        mvc.perform(multipart("/employer/company/images")
                        .file(new MockMultipartFile("files", "../x.png", "image/png", png))
                        .with(boss).with(csrf()))
                .andExpect(flash().attributeCount(0));
        Long image = images.findAll().getFirst().getId();
        mvc.perform(get("/company-images/" + image)).andExpect(content().bytes(png));
        mvc.perform(get(url)).andExpect(content().string(containsString("/company-images/" + image)));
        mvc.perform(get("/employer/company").with(boss)).andExpect(status().isOk());
        mvc.perform(post("/employer/company/images/" + image + "/delete").with(other).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/employer/company/images/" + image + "/delete").with(boss).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/company-images/" + image)).andExpect(status().isNotFound());

        // Người khác không sửa hay đóng được tin
        mvc.perform(get("/employer/jobs/" + job.getId() + "/edit").with(other)).andExpect(status().isNotFound());
        mvc.perform(post("/employer/jobs/" + job.getId() + "/close").with(other).with(csrf()))
                .andExpect(status().isNotFound());

        mvc.perform(get("/employer/jobs/" + job.getId() + "/edit").with(boss)).andExpect(status().isOk());
        mvc.perform(post("/employer/jobs/" + job.getId() + "/close").with(boss).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertEquals(JobStatus.CLOSED, jobs.findById(job.getId()).orElseThrow().getStatus());
        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(post("/admin/jobs/" + job.getId() + "/approve").with(admin).with(csrf()))
                .andExpect(status().isConflict());

        // Dữ liệu sai thì hiện lại form
        mvc.perform(jobPost("/employer/jobs/new", "").with(boss)).andExpect(status().isOk());
    }
}
