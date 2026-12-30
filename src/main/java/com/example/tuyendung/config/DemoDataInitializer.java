package com.example.tuyendung.config;

import com.example.tuyendung.entity.Company;
import com.example.tuyendung.entity.Job;
import com.example.tuyendung.entity.JobStatus;
import com.example.tuyendung.entity.Role;
import com.example.tuyendung.repository.CompanyRepository;
import com.example.tuyendung.repository.JobRepository;
import com.example.tuyendung.service.UserService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Dữ liệu giả để demo, chỉ chạy khi đặt SEED_DEMO=true. Mọi công ty đều không có thật. */
@Component
@Order(1)
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true")
public class DemoDataInitializer implements ApplicationRunner {

    private record SeedJob(String title, String category, String skills, int from, int to) {
    }

    private record SeedCompany(String name, String region, String address, String description,
                               List<SeedJob> jobs) {
        SeedCompany(String name, String region, String address, String description, SeedJob... jobs) {
            this(name, region, address, description, List.of(jobs));
        }
    }

    private static final List<SeedCompany> COMPANIES = List.of(
            new SeedCompany("Công ty TNHH Phần mềm Sao Mai", "Hà Nội",
                    "Tầng 8, tòa nhà mẫu, quận Cầu Giấy, Hà Nội",
                    "Gia công và phát triển phần mềm quản lý cho doanh nghiệp.",
                    new SeedJob("Lập trình viên Java", "Lập trình viên", "Java, SQL, Làm việc nhóm", 12, 22),
                    new SeedJob("Nhân viên kiểm thử", "Kiểm thử phần mềm", "Kiểm thử, SQL", 9, 15)),
            new SeedCompany("Công ty CP Công nghệ Biển Đông", "Hải Phòng",
                    "Số 25 đường Mẫu, quận Ngô Quyền, Hải Phòng",
                    "Giải pháp phần mềm cho cảng biển và kho vận.",
                    new SeedJob("Lập trình viên C#", "Lập trình viên", "C#, SQL", 11, 20),
                    new SeedJob("Chuyên viên phân tích nghiệp vụ", "Phân tích nghiệp vụ", "SQL, Giao tiếp, Tiếng Anh", 14, 22)),
            new SeedCompany("Công ty TNHH Giải pháp Số Sông Hàn", "Đà Nẵng",
                    "Khu công viên phần mềm mẫu, quận Hải Châu, Đà Nẵng",
                    "Xây dựng website và ứng dụng di động.",
                    new SeedJob("Lập trình viên Web", "Lập trình viên", "JavaScript, HTML/CSS, PHP", 10, 18),
                    new SeedJob("Thiết kế giao diện UI/UX", "Thiết kế", "Figma, HTML/CSS", 10, 17)),
            new SeedCompany("Công ty CP Thương mại Phương Nam", "TP. Hồ Chí Minh",
                    "Số 100 đường Mẫu, quận 7, TP. Hồ Chí Minh",
                    "Phân phối hàng tiêu dùng và bán hàng trực tuyến.",
                    new SeedJob("Nhân viên kinh doanh", "Kinh doanh", "Bán hàng, Giao tiếp", 8, 20),
                    new SeedJob("Nhân viên chăm sóc khách hàng", "Chăm sóc khách hàng", "Giao tiếp, Excel", 7, 11)),
            new SeedCompany("Công ty TNHH Truyền thông Cánh Diều", "Hà Nội",
                    "Số 12 ngõ Mẫu, quận Đống Đa, Hà Nội",
                    "Dịch vụ tiếp thị số và sản xuất nội dung.",
                    new SeedJob("Chuyên viên Marketing online", "Marketing", "Marketing online, Photoshop", 10, 16),
                    new SeedJob("Nhân viên thiết kế nội dung", "Thiết kế", "Photoshop, Figma, Làm việc nhóm", 9, 14)),
            new SeedCompany("Công ty CP Logistics Đất Cảng", "Hải Phòng",
                    "Khu công nghiệp mẫu, huyện Thủy Nguyên, Hải Phòng",
                    "Vận tải và lưu kho hàng hóa xuất nhập khẩu.",
                    new SeedJob("Kỹ thuật viên vận hành hệ thống kho", "Kỹ thuật - Vận hành", "Excel, Làm việc nhóm", 9, 13),
                    new SeedJob("Kế toán kho", "Kế toán", "Excel, Kế toán thuế", 8, 12)),
            new SeedCompany("Công ty TNHH Thiết kế Nắng Mới", "TP. Hồ Chí Minh",
                    "Số 45 đường Mẫu, quận 3, TP. Hồ Chí Minh",
                    "Thiết kế thương hiệu, giao diện và ấn phẩm.",
                    new SeedJob("Thiết kế đồ họa", "Thiết kế", "Photoshop, Figma", 9, 15),
                    new SeedJob("Nhân viên kinh doanh dịch vụ thiết kế", "Kinh doanh", "Bán hàng, Giao tiếp, Tiếng Anh", 9, 18)),
            new SeedCompany("Công ty CP Điện tử Kinh Bắc", "Bắc Ninh",
                    "Lô B3, khu công nghiệp mẫu, Bắc Ninh",
                    "Sản xuất và kiểm định linh kiện điện tử.",
                    new SeedJob("Lập trình viên Python", "Lập trình viên", "Python, SQL, Tiếng Anh", 13, 21),
                    new SeedJob("Chuyên viên nhân sự", "Nhân sự", "Tuyển dụng, Giao tiếp, Excel", 10, 14)),
            new SeedCompany("Công ty TNHH Du lịch Vịnh Xanh", "Quảng Ninh",
                    "Số 8 đường Mẫu, phường Bãi Cháy, Quảng Ninh",
                    "Tổ chức tour và dịch vụ lưu trú.",
                    new SeedJob("Nhân viên điều hành tour", "Chăm sóc khách hàng", "Giao tiếp, Tiếng Anh", 8, 13),
                    new SeedJob("Nhân viên Marketing du lịch", "Marketing", "Marketing online, Tiếng Anh", 9, 14)),
            new SeedCompany("Công ty CP Kế toán Tư vấn Tây Đô", "Cần Thơ",
                    "Số 30 đường Mẫu, quận Ninh Kiều, Cần Thơ",
                    "Dịch vụ kế toán, thuế cho doanh nghiệp nhỏ.",
                    new SeedJob("Kế toán tổng hợp", "Kế toán", "Kế toán thuế, Excel", 10, 15),
                    new SeedJob("Thực tập sinh tuyển dụng", "Nhân sự", "Tuyển dụng, Làm việc nhóm", 4, 6)));

    private final UserService userService;
    private final CompanyRepository companies;
    private final JobRepository jobs;

    public DemoDataInitializer(UserService userService, CompanyRepository companies, JobRepository jobs) {
        this.userService = userService;
        this.companies = companies;
        this.jobs = jobs;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (int i = 0; i < COMPANIES.size(); i++) {
            String email = "congty" + (i + 1) + "@demo.local";
            if (userService.emailExists(email)) {
                continue;
            }
            SeedCompany seed = COMPANIES.get(i);
            Company company = new Company();
            company.setOwner(userService.create("Tuyển dụng " + (i + 1), email, "demo123456", Role.EMPLOYER));
            company.setName(seed.name());
            company.setAddress(seed.address());
            company.setDescription(seed.description());
            company.setFacilities("Văn phòng có điều hòa, máy tính làm việc, khu nghỉ trưa và chỗ để xe.");
            company.setBenefits("Đóng bảo hiểm đầy đủ, thưởng lễ Tết, đào tạo khi mới vào, du lịch hằng năm.");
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
                job.setDeadline(LocalDate.now().plusMonths(3));
                job.setRequirements("Nắm được các kỹ năng: " + item.skills()
                        + ".\nChủ động, có trách nhiệm, chấp nhận ứng viên mới ra trường nếu chịu học.");
                job.setDescription("Đảm nhận công việc của vị trí " + item.title()
                        + ".\nPhối hợp với các bộ phận liên quan và báo cáo tiến độ hằng tuần.");
                job.setStatus(JobStatus.OPEN);
                jobs.save(job);
            }
        }
    }
}
