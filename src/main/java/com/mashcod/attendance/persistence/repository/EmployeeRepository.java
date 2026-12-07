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

    Optional<Employee> findByUserId(UUID userId);

    Page<Employee> findByCompanyId(UUID companyId, Pageable pageable);

    long countByCompanyIdAndStatus(UUID companyId, String status);
}
