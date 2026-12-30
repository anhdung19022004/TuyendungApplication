package com.example.tuyendung.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CompanyForm {

    @NotBlank(message = "Vui lòng nhập tên công ty")
    @Size(max = 200, message = "Tối đa 200 ký tự")
    private String name;

    @Size(max = 255, message = "Tối đa 255 ký tự")
    private String address;

    @Size(max = 2000, message = "Tối đa 2000 ký tự")
    private String description;

    @Size(max = 2000, message = "Tối đa 2000 ký tự")
    private String facilities;

    @Size(max = 2000, message = "Tối đa 2000 ký tự")
    private String benefits;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getFacilities() { return facilities; }
    public void setFacilities(String facilities) { this.facilities = facilities; }

    public String getBenefits() { return benefits; }
    public void setBenefits(String benefits) { this.benefits = benefits; }
}
