package com.example.tuyendung.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "company_images")
public class CompanyImage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Company company;
    @Column(nullable = false)
    private String fileName;

    protected CompanyImage() {
    }

    public CompanyImage(Company company, String fileName) {
        this.company = company;
        this.fileName = fileName;
    }

    public Long getId() { return id; }
    public String getFileName() { return fileName; }
}
