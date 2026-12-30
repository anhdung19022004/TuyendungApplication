package com.example.tuyendung.repository;

import com.example.tuyendung.entity.Company;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    Optional<Company> findByOwnerEmail(String email);
}
