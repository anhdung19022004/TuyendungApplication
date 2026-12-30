package com.example.tuyendung.repository;

import com.example.tuyendung.entity.CompanyImage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyImageRepository extends JpaRepository<CompanyImage, Long> {

    List<CompanyImage> findByCompanyIdOrderById(Long companyId);

    long countByCompanyId(Long companyId);

    Optional<CompanyImage> findByIdAndCompanyOwnerEmail(Long id, String email);
}
