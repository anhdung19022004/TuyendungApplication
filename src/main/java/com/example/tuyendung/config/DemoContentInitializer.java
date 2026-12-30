package com.example.tuyendung.config;

import com.example.tuyendung.entity.*;
import com.example.tuyendung.repository.*;
import com.example.tuyendung.service.UserService;
import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Thêm 20 công ty, ảnh, logo và hoạt động giả (ứng viên, đơn, lịch hẹn, hỏi đáp) để demo.
 * Chỉ chạy khi SEED_DEMO=true. Mọi người và công ty đều không có thật.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true")
public class DemoContentInitializer implements ApplicationRunner {

    private static final int PHOTOS = 11;
    private static final Color[] COLORS = {new Color(0x2F6690), new Color(0x2E7D6B), new Color(0x8A5A44),
            new Color(0x5B5F97), new Color(0x9A4D6B), new Color(0x4F6D3A)};

    private record SeedJob(String title, String category, String skills, int from, int to) {
    }

    private record Seed(String name, String region, String description, List<SeedJob> jobs) {
        Seed(String name, String region, String description, SeedJob... jobs) {
            this(name, region, description, List.of(jobs));
        }
    }

    private static final List<Seed> COMPANIES = List.of(
            new Seed("Công ty CP Ngân hàng Số Hồng Hà", "Hà Nội", "Phát triển nền tảng ngân hàng số và ví điện tử.",
                    new SeedJob("Lập trình viên Java Backend", "Lập trình viên", "Java, SQL, Tiếng Anh", 18, 30), new SeedJob("Kiểm thử tự động", "Kiểm thử phần mềm", "Kiểm thử, Java, SQL", 14, 22)),
            new Seed("Công ty TNHH Giáo dục Trí Việt", "Hà Nội", "Trung tâm đào tạo kỹ năng và ngoại ngữ.",
                    new SeedJob("Chuyên viên tư vấn tuyển sinh", "Kinh doanh", "Giao tiếp, Bán hàng", 8, 15), new SeedJob("Chuyên viên nội dung học liệu", "Marketing", "Tiếng Anh, Làm việc nhóm", 9, 13)),
            new Seed("Công ty CP Dược phẩm An Khang", "Đà Nẵng", "Phân phối dược phẩm và thiết bị y tế.",
                    new SeedJob("Nhân viên kinh doanh khu vực", "Kinh doanh", "Bán hàng, Giao tiếp", 10, 20), new SeedJob("Kế toán công nợ", "Kế toán", "Excel, Kế toán thuế", 9, 12)),
            new Seed("Công ty TNHH Nội thất Gỗ Việt", "Đồng Nai", "Sản xuất nội thất gỗ xuất khẩu.",
                    new SeedJob("Kỹ thuật viên sản xuất", "Kỹ thuật - Vận hành", "Làm việc nhóm, Excel", 9, 14), new SeedJob("Thiết kế sản phẩm", "Thiết kế", "Photoshop, Figma", 11, 17)),
            new Seed("Công ty CP Năng lượng Xanh Miền Trung", "Khánh Hòa", "Tư vấn và lắp đặt điện mặt trời.",
                    new SeedJob("Kỹ sư vận hành", "Kỹ thuật - Vận hành", "Làm việc nhóm, Tiếng Anh", 13, 20), new SeedJob("Nhân viên tư vấn giải pháp", "Kinh doanh", "Bán hàng, Giao tiếp", 9, 18)),
            new Seed("Công ty TNHH Game Studio Mây Trắng", "TP. Hồ Chí Minh", "Phát triển trò chơi trên di động.",
                    new SeedJob("Lập trình viên Unity", "Lập trình viên", "C#, Làm việc nhóm", 15, 28), new SeedJob("Họa sĩ 2D", "Thiết kế", "Photoshop, Figma", 12, 20)),
            new Seed("Công ty CP Thực phẩm Sạch Đồng Xanh", "Lâm Đồng", "Trồng trọt và chế biến nông sản sạch.",
                    new SeedJob("Nhân viên Marketing online", "Marketing", "Marketing online, Photoshop", 9, 14), new SeedJob("Nhân viên quản lý chất lượng", "Kỹ thuật - Vận hành", "Excel, Giao tiếp", 8, 12)),
            new Seed("Công ty TNHH Phần mềm Lam Sơn", "Thanh Hóa", "Phần mềm quản lý trường học và bệnh viện.",
                    new SeedJob("Lập trình viên PHP", "Lập trình viên", "PHP, SQL, HTML/CSS", 9, 16), new SeedJob("Nhân viên triển khai phần mềm", "Chăm sóc khách hàng", "Giao tiếp, SQL", 8, 12)),
            new Seed("Công ty CP Xây dựng Trường Thành", "Nghệ An", "Thi công công trình dân dụng.",
                    new SeedJob("Kế toán công trình", "Kế toán", "Excel, Kế toán thuế", 10, 14), new SeedJob("Chuyên viên hành chính nhân sự", "Nhân sự", "Tuyển dụng, Excel", 9, 13)),
            new Seed("Công ty TNHH Lữ hành Cố Đô", "Huế", "Tour du lịch văn hóa và di sản.",
                    new SeedJob("Hướng dẫn viên tiếng Anh", "Chăm sóc khách hàng", "Tiếng Anh, Giao tiếp", 10, 18), new SeedJob("Cộng tác viên nội dung du lịch", "Marketing", "Marketing online, Tiếng Anh", 6, 10)),
            new Seed("Công ty CP Hạ tầng Mạng Việt Tín", "Hà Nội", "Triển khai hạ tầng mạng và máy chủ.",
                    new SeedJob("Kỹ thuật viên hỗ trợ hệ thống", "Kỹ thuật - Vận hành", "Giao tiếp, Làm việc nhóm", 10, 15), new SeedJob("Lập trình viên Python", "Lập trình viên", "Python, SQL", 15, 25)),
            new Seed("Công ty TNHH May mặc Sen Hồng", "Hải Phòng", "May gia công hàng thời trang.",
                    new SeedJob("Nhân viên xuất nhập khẩu", "Kinh doanh", "Tiếng Anh, Excel", 11, 16), new SeedJob("Chuyên viên tuyển dụng", "Nhân sự", "Tuyển dụng, Giao tiếp", 9, 13)),
            new Seed("Công ty CP Thương mại Điện tử Chợ Nhanh", "TP. Hồ Chí Minh", "Sàn mua bán trực tuyến cho hộ kinh doanh.",
                    new SeedJob("Lập trình viên Frontend", "Lập trình viên", "JavaScript, HTML/CSS", 14, 24), new SeedJob("Chăm sóc khách hàng trực tuyến", "Chăm sóc khách hàng", "Giao tiếp, Excel", 8, 11)),
            new Seed("Công ty TNHH Cơ khí Chính xác Kim Long", "Bắc Ninh", "Gia công linh kiện cơ khí.",
                    new SeedJob("Kỹ sư quy trình", "Kỹ thuật - Vận hành", "Excel, Tiếng Anh", 12, 18), new SeedJob("Nhân viên kế hoạch sản xuất", "Phân tích nghiệp vụ", "Excel, Làm việc nhóm", 10, 14)),
            new Seed("Công ty CP Vận tải Biển Hạ Long", "Quảng Ninh", "Vận tải hàng hóa đường biển.",
                    new SeedJob("Chuyên viên điều phối", "Kỹ thuật - Vận hành", "Tiếng Anh, Giao tiếp", 11, 17), new SeedJob("Kế toán thanh toán", "Kế toán", "Excel, Kế toán thuế", 9, 12)),
            new Seed("Công ty TNHH Thủy sản Phú Sa", "Cần Thơ", "Chế biến thủy sản xuất khẩu.",
                    new SeedJob("Nhân viên kinh doanh quốc tế", "Kinh doanh", "Tiếng Anh, Bán hàng", 12, 22), new SeedJob("Nhân viên nhân sự", "Nhân sự", "Tuyển dụng, Excel", 8, 11)),
            new Seed("Công ty CP Trí tuệ Dữ liệu Sao Việt", "Đà Nẵng", "Phân tích dữ liệu cho doanh nghiệp.",
                    new SeedJob("Chuyên viên phân tích dữ liệu", "Phân tích nghiệp vụ", "SQL, Python, Excel", 16, 28), new SeedJob("Thực tập sinh lập trình", "Lập trình viên", "Python, Làm việc nhóm", 4, 7)),
            new Seed("Công ty TNHH Sự kiện Pháo Hoa", "Hà Nội", "Tổ chức sự kiện và hội nghị.",
                    new SeedJob("Nhân viên tổ chức sự kiện", "Marketing", "Giao tiếp, Làm việc nhóm", 9, 15), new SeedJob("Thiết kế đồ họa sự kiện", "Thiết kế", "Photoshop, Figma", 10, 15)),
            new Seed("Công ty CP Bảo hiểm Vững Tâm", "Đồng Nai", "Tư vấn bảo hiểm cá nhân và doanh nghiệp.",
                    new SeedJob("Chuyên viên tư vấn bảo hiểm", "Kinh doanh", "Bán hàng, Giao tiếp", 8, 25), new SeedJob("Chuyên viên bồi thường", "Chăm sóc khách hàng", "Excel, Giao tiếp", 10, 14)),
            new Seed("Công ty TNHH Công nghệ Y tế Minh Đức", "TP. Hồ Chí Minh", "Phần mềm quản lý phòng khám.",
                    new SeedJob("Phân tích nghiệp vụ y tế", "Phân tích nghiệp vụ", "SQL, Giao tiếp", 14, 22), new SeedJob("Nhân viên kiểm thử phần mềm", "Kiểm thử phần mềm", "Kiểm thử, SQL", 10, 16)));

    private static final String[] CANDIDATES = {"Nguyễn Minh Anh", "Trần Quốc Bảo", "Lê Thu Hà", "Phạm Đức Huy",
            "Hoàng Ngọc Lan", "Vũ Tuấn Kiệt", "Đặng Mai Phương", "Bùi Thanh Tùng", "Đỗ Khánh Linh",
            "Ngô Gia Hân", "Dương Văn Nam", "Lý Bích Ngọc"};

    private static final String[][] QUESTIONS = {
            {"Công ty có nhận sinh viên mới tốt nghiệp không ạ?",
                    "Chào bạn, công ty có nhận. Bạn sẽ được hướng dẫn trong 2 tháng đầu."},
            {"Thời gian làm việc của vị trí này như thế nào ạ?",
                    "Thứ Hai đến thứ Sáu, từ 8h30 đến 17h30, nghỉ trưa 1 tiếng."},
            {"Thử việc bao lâu và lương thử việc bao nhiêu ạ?",
                    "Thử việc 2 tháng, hưởng 85% lương chính thức bạn nhé."},
            {"Vị trí này có được làm từ xa không ạ?",
                    "Sau thử việc bạn được làm từ xa 1 ngày mỗi tuần."},
            {"Quy trình phỏng vấn gồm mấy vòng ạ?", null},
            {"Công ty có hỗ trợ chỗ ở cho người ở tỉnh khác không?", null}};

    private final UserService userService;
    private final UserRepository users;
    private final CompanyRepository companies;
    private final CompanyImageRepository images;
    private final JobRepository jobs;
    private final ResumeRepository resumes;
    private final ApplicationRepository applications;
    private final ApplicationHistoryRepository history;
    private final InterviewRepository interviews;
    private final CommentRepository comments;
    private final Path uploads;
    private final Random random = new Random(2026);

    public DemoContentInitializer(UserService userService, UserRepository users, CompanyRepository companies,
                                  CompanyImageRepository images, JobRepository jobs, ResumeRepository resumes,
                                  ApplicationRepository applications, ApplicationHistoryRepository history,
                                  InterviewRepository interviews, CommentRepository comments,
                                  @Value("${app.upload-dir}") String uploadDir) {
        this.userService = userService;
        this.users = users;
        this.companies = companies;
        this.images = images;
        this.jobs = jobs;
        this.resumes = resumes;
        this.applications = applications;
        this.history = history;
        this.interviews = interviews;
        this.comments = comments;
        this.uploads = Path.of(uploadDir).toAbsolutePath();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        addCompanies();
        List<Job> demoJobs = decorate();
        addHighlights(demoJobs);
        addActivity(demoJobs);
    }

    private void addHighlights(List<Job> demoJobs) {
        String[] highlights = {
                "Lương tháng 13, xét tăng lương 2 lần/năm",
                "Làm từ xa 1 ngày mỗi tuần",
                "Được đào tạo bài bản, có người kèm cặp",
                "Nghỉ thứ Bảy và Chủ nhật, giờ làm linh hoạt",
                "Thưởng theo dự án, du lịch hằng năm",
                "Nhận sinh viên mới tốt nghiệp",
                "Hỗ trợ ăn trưa và gửi xe miễn phí"};
        for (int i = 0; i < demoJobs.size(); i++) {
            if (demoJobs.get(i).getHighlight() == null) {
                demoJobs.get(i).setHighlight(highlights[i % highlights.length]);
            }
        }
    }

    private void addCompanies() {
        for (int i = 0; i < COMPANIES.size(); i++) {
            String email = "congty" + (i + 11) + "@demo.local";
            if (userService.emailExists(email)) {
                continue;
            }
            Seed seed = COMPANIES.get(i);
            Company company = new Company();
            company.setOwner(userService.create("Tuyển dụng " + (i + 11), email, "demo123456", Role.EMPLOYER));
            company.setName(seed.name());
            company.setAddress("Số " + (i + 7) + " đường Mẫu, " + seed.region());
            company.setDescription(seed.description() + " Đội ngũ hơn " + (30 + i * 7)
                    + " người, đề cao tinh thần học hỏi và hợp tác.");
            company.setFacilities("Văn phòng rộng, máy tính cấu hình tốt, phòng họp, khu ăn trưa và bãi gửi xe.");
            company.setBenefits("Bảo hiểm đầy đủ, lương tháng 13, xét tăng lương hằng năm, khám sức khỏe định kỳ.");
            companies.save(company);
            for (SeedJob item : seed.jobs()) {
                Job job = new Job();
                job.setCompany(company);
                job.setTitle(item.title());
                job.setCategory(item.category());
                job.setSkills(item.skills());
                job.setLocation(seed.region());
                job.setSalaryMin(item.from() * 1_000_000L);
                job.setSalaryMax(item.to() * 1_000_000L);
                job.setDeadline(LocalDate.now().plusDays(30 + random.nextInt(60)));
                job.setRequirements("Thành thạo hoặc đã từng làm việc với: " + item.skills()
                        + ".\nCẩn thận, có trách nhiệm, sẵn sàng học hỏi.");
                job.setDescription("Thực hiện công việc của vị trí " + item.title()
                        + ".\nPhối hợp với các bộ phận và báo cáo kết quả hằng tuần.");
                job.setStatus(JobStatus.OPEN);
                job.setCreatedAt(null);
                jobs.save(job);
            }
        }
    }

    /** Gắn logo, ảnh, ngày đăng và lượt xem cho các công ty mẫu chưa có. */
    private List<Job> decorate() throws IOException {
        List<Job> result = new ArrayList<>();
        for (int i = 0; i < 10 + COMPANIES.size(); i++) {
            String email = "congty" + (i + 1) + "@demo.local";
            var found = companies.findByOwnerEmail(email);
            if (found.isEmpty()) {
                continue;
            }
            Company company = found.get();
            User owner = company.getOwner();
            if (owner.getAvatarFile() == null) {
                String shortName = company.getName().replaceFirst("^Công ty (TNHH|CP) ", "");
                owner.setAvatarFile(drawAvatar(initials(shortName), COLORS[i % COLORS.length]));
            }
            if (images.countByCompanyId(company.getId()) == 0) {
                for (int k = 0; k < 3; k++) {
                    addPhoto(company, (i + k * 4) % PHOTOS + 1);
                }
            }
            for (Job job : jobs.findByCompanyOwnerEmailOrderByIdDesc(email)) {
                if (job.getViews() == 0) {
                    job.setViews(40 + random.nextInt(600));
                    job.setCreatedAt(Instant.now().minus(Duration.ofHours(2 + random.nextInt(480))));
                }
                result.add(job);
            }
        }
        return result;
    }

    private void addActivity(List<Job> demoJobs) throws IOException {
        if (demoJobs.isEmpty() || userService.emailExists("ungvien1@demo.local")) {
            return;
        }
        ApplicationStatus[] statuses = {ApplicationStatus.SUBMITTED, ApplicationStatus.REVIEWING,
                ApplicationStatus.SUBMITTED, ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED,
                ApplicationStatus.REVIEWING};
        List<User> candidates = new ArrayList<>();
        for (int i = 0; i < CANDIDATES.length; i++) {
            User user = userService.create(CANDIDATES[i], "ungvien" + (i + 1) + "@demo.local",
                    "demo123456", Role.CANDIDATE);
            user.setPhone("0900 000 " + (100 + i));
            user.setBirthDate(LocalDate.of(1998 + i % 6, 1 + i % 12, 3 + i));
            user.setGender(i % 2 == 0 ? "Nữ" : "Nam");
            user.setAddress(demoJobs.get(i * 3 % demoJobs.size()).getLocation());
            user.setEducation("Đại học (trường minh họa), tốt nghiệp năm " + (2020 + i % 6));
            user.setExperience((1 + i % 4) + " năm làm việc ở vị trí liên quan.");
            user.setAbout("Chăm chỉ, ham học và mong muốn gắn bó lâu dài.");
            user.setAvatarFile(drawAvatar(initials(CANDIDATES[i]), COLORS[(i + 2) % COLORS.length]));
            candidates.add(user);

            Resume resume = new Resume();
            resume.setCandidate(user);
            resume.setFileName("CV_minh_hoa_" + (i + 1) + ".pdf");
            resume.setStoragePath(writeCv(i + 1));
            resumes.save(resume);

            for (int k = 0; k < 5; k++) {
                Job job = demoJobs.get((i * 7 + k * 11) % demoJobs.size());
                if (applications.existsByCandidateEmailAndJobId(user.getEmail(), job.getId())) {
                    continue;
                }
                Application application = new Application();
                application.setCandidate(user);
                application.setJob(job);
                application.setResume(resume);
                application.setStatus(statuses[(i + k) % statuses.length]);
                applications.save(application);
                ApplicationHistory entry = new ApplicationHistory();
                entry.setApplication(application);
                entry.setNewStatus(application.getStatus());
                entry.setChangedBy(user);
                history.save(entry);
                if (application.getStatus() == ApplicationStatus.REVIEWING) {
                    Interview interview = new Interview(application);
                    interview.schedule(LocalDateTime.now().plusDays(2 + i).withHour(9 + k).withMinute(0),
                            job.getCompany().getAddress(), "Bạn mang theo bản CV in nhé.");
                    interviews.save(interview);
                }
            }
        }
        for (int i = 0; i < demoJobs.size(); i++) {
            Job job = demoJobs.get(i);
            for (int k = 0; k < 1 + i % 3; k++) {
                String[] pair = QUESTIONS[(i + k * 2) % QUESTIONS.length];
                Comment question = new Comment(job, candidates.get((i + k * 5) % candidates.size()), null, pair[0]);
                question.setCreatedAt(Instant.now().minus(Duration.ofHours(5 + random.nextInt(200))));
                comments.save(question);
                // Tin phải được đăng trước khi có câu hỏi
                if (job.getCreatedAt().isAfter(question.getCreatedAt())) {
                    job.setCreatedAt(question.getCreatedAt().minus(Duration.ofHours(6)));
                }
                if (pair[1] != null) {
                    Comment reply = new Comment(job, job.getCompany().getOwner(), question, pair[1]);
                    reply.setCreatedAt(question.getCreatedAt().plus(Duration.ofHours(1 + random.nextInt(4))));
                    comments.save(reply);
                }
            }
        }
    }

    private void addPhoto(Company company, int number) throws IOException {
        Path directory = Files.createDirectories(uploads.resolve("company"));
        String name = UUID.randomUUID() + ".jpg";
        try (InputStream in = new ClassPathResource("demo-images/photo" + number + ".jpg").getInputStream()) {
            Files.copy(in, directory.resolve(name));
        }
        images.save(new CompanyImage(company, name));
    }

    private static String initials(String name) {
        String[] words = name.trim().split("\\s+");
        String first = words[Math.max(0, words.length - 2)].substring(0, 1);
        return (first + words[words.length - 1].substring(0, 1)).toUpperCase();
    }

    private String drawAvatar(String text, Color color) {
        BufferedImage image = new BufferedImage(240, 240, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(color);
        g.fillRect(0, 0, 240, 240);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 96));
        var metrics = g.getFontMetrics();
        g.drawString(text, (240 - metrics.stringWidth(text)) / 2, (240 - metrics.getHeight()) / 2 + metrics.getAscent());
        g.dispose();
        try {
            Path directory = Files.createDirectories(uploads.resolve("avatar"));
            String name = UUID.randomUUID() + ".png";
            ImageIO.write(image, "png", directory.resolve(name).toFile());
            return name;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Tạo file PDF một trang đơn giản làm CV mẫu. */
    private String writeCv(int number) throws IOException {
        String text = "BT /F1 18 Tf 60 780 Td (CV minh hoa so " + number + " - du lieu demo) Tj ET";
        String[] objects = {"<< /Type /Catalog /Pages 2 0 R >>", "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R "
                        + "/Resources << /Font << /F1 5 0 R >> >> >>",
                "<< /Length " + text.length() + " >>\nstream\n" + text + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"};
        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        StringBuilder xref = new StringBuilder("xref\n0 6\n0000000000 65535 f \n");
        for (int i = 0; i < objects.length; i++) {
            xref.append(String.format("%010d 00000 n %n", pdf.length()).replace("\r", ""));
            pdf.append(i + 1).append(" 0 obj\n").append(objects[i]).append("\nendobj\n");
        }
        int start = pdf.length();
        pdf.append(xref).append("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n").append(start).append("\n%%EOF");
        Path directory = Files.createDirectories(uploads.resolve("resume"));
        String name = UUID.randomUUID() + ".pdf";
        Files.writeString(directory.resolve(name), pdf, StandardCharsets.US_ASCII);
        return name;
    }
}
