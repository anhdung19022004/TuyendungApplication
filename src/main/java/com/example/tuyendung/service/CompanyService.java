package com.example.tuyendung.service;

import com.example.tuyendung.dto.CompanyForm;
import com.example.tuyendung.entity.Company;
import com.example.tuyendung.repository.CompanyRepository;
import com.example.tuyendung.repository.UserRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {

    private final CompanyRepository companies;
    private final UserRepository users;

    public CompanyService(CompanyRepository companies, UserRepository users) {
        this.companies = companies;
        this.users = users;
    }

    public Optional<Company> findByOwner(String email) {
        return companies.findByOwnerEmail(email);
    }

    @Transactional
    public void save(String email, CompanyForm form) {
        Company company = companies.findByOwnerEmail(email).orElseGet(() -> {
            Company created = new Company();
            created.setOwner(users.findByEmail(email).orElseThrow());
            return created;
        });
        company.setName(form.getName().trim());
        company.setAddress(form.getAddress());
        company.setDescription(form.getDescription());
        company.setFacilities(form.getFacilities());
        company.setBenefits(form.getBenefits());
        companies.save(company);
    }
}
