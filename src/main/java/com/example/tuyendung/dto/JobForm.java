package com.example.tuyendung.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;

public class JobForm {

    @NotBlank(message = "Vui lòng nhập tiêu đề")
    @Size(max = 200, message = "Tối đa 200 ký tự")
    private String title;

    @Size(max = 120, message = "Tối đa 120 ký tự")
    private String highlight;

    @NotBlank(message = "Vui lòng nhập mô tả công việc")
    @Size(max = 4000, message = "Tối đa 4000 ký tự")
    private String description;

    @NotBlank(message = "Vui lòng nêu yêu cầu đối với ứng viên")
    @Size(max = 4000, message = "Tối đa 4000 ký tự")
    private String requirements;

    @NotEmpty(message = "Chọn ít nhất một kỹ năng")
    private List<String> skills = new ArrayList<>();

    @NotBlank(message = "Vui lòng chọn khu vực")
    private String location;

    @NotBlank(message = "Vui lòng chọn nhóm vị trí")
    private String category;

    @PositiveOrZero(message = "Lương không được âm")
    private Long salaryMin;

    @PositiveOrZero(message = "Lương không được âm")
    private Long salaryMax;

    @FutureOrPresent(message = "Hạn nộp không được ở quá khứ")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate deadline;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getHighlight() { return highlight; }
    public void setHighlight(String highlight) { this.highlight = highlight; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public Long getSalaryMin() { return salaryMin; }
    public void setSalaryMin(Long salaryMin) { this.salaryMin = salaryMin; }

    public Long getSalaryMax() { return salaryMax; }
    public void setSalaryMax(Long salaryMax) { this.salaryMax = salaryMax; }

    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }

    public String getRequirements() { return requirements; }
    public void setRequirements(String requirements) { this.requirements = requirements; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
