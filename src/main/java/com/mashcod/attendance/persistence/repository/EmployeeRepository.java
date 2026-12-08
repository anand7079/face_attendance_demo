package com.mashcod.attendance.persistence.repository;

import com.mashcod.attendance.persistence.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    Optional<Employee> findByEmployeeCode(String employeeCode);

    Optional<Employee> findByCompanyIdAndEmployeeCode(UUID companyId, String employeeCode);

    boolean existsByCompanyIdAndEmployeeCode(UUID companyId, String employeeCode);

    Optional<Employee> findByUserId(UUID userId);

    Optional<Employee> findByIdAndCompanyId(UUID id, UUID companyId);

    Page<Employee> findByCompanyId(UUID companyId, Pageable pageable);

    Page<Employee> findByCompanyIdAndStatusOrderByCreatedAtDesc(UUID companyId, String status, Pageable pageable);

    long countByCompanyIdAndStatus(UUID companyId, String status);
}
