package com.mashcod.attendance.persistence.repository;

import com.mashcod.attendance.persistence.entity.Office;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OfficeRepository extends JpaRepository<Office, UUID> {

    Optional<Office> findByCompanyIdAndActiveTrue(UUID companyId);

    Optional<Office> findFirstByCompanyId(UUID companyId);

    Page<Office> findByCompanyId(UUID companyId, Pageable pageable);
}
