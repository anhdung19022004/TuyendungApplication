package com.example.tuyendung.service;

import java.util.List;

/** Danh sách chọn sẵn dùng chung cho đăng bài và tìm việc. */
public final class Catalog {

    public static final List<String> CATEGORIES = List.of(
            "Lập trình viên", "Kiểm thử phần mềm", "Phân tích nghiệp vụ", "Thiết kế", "Marketing",
            "Kinh doanh", "Kế toán", "Nhân sự", "Chăm sóc khách hàng", "Kỹ thuật - Vận hành");

    public static final List<String> SKILLS = List.of(
            "Java", "Python", "JavaScript", "C#", "PHP", "SQL", "HTML/CSS", "Kiểm thử", "Figma",
            "Photoshop", "Excel", "Tiếng Anh", "Giao tiếp", "Bán hàng", "Marketing online",
            "Kế toán thuế", "Tuyển dụng", "Làm việc nhóm");

    public static final List<String> REGIONS = List.of(
            "Hà Nội", "Hải Phòng", "Quảng Ninh", "Bắc Ninh", "Thanh Hóa", "Nghệ An", "Huế",
            "Đà Nẵng", "Khánh Hòa", "Lâm Đồng", "TP. Hồ Chí Minh", "Đồng Nai", "Cần Thơ");

    private Catalog() {
    }
}
