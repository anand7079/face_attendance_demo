package com.mashcod.attendance.persistence.repository;

import com.mashcod.attendance.persistence.entity.Company;
import com.mashcod.attendance.persistence.entity.Employee;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class EmployeeRepositoryTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    private Company createCompany() {
        Company company = new Company();
        company.setName("MASHCOD Demo");
        company.setCode("MASH001");
        company.setStatus("ACTIVE");
        return companyRepository.save(company);
    }

    @Test
    @Transactional
    void saveAndFindEmployee() {
        Company company = createCompany();

        Employee employee = new Employee();
        employee.setCompanyId(company.getId());
        employee.setEmployeeCode("EMP001");
        employee.setFullName("John Doe");
        employee.setDepartment("Engineering");
        employee.setStatus("ACTIVE");

        Employee saved = employeeRepository.save(employee);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmployeeCode()).isEqualTo("EMP001");

        Optional<Employee> found = employeeRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getFullName()).isEqualTo("John Doe");
    }

    @Test
    @Transactional
    void findByEmployeeCode() {
        Company company = createCompany();

        Employee employee = new Employee();
        employee.setCompanyId(company.getId());
        employee.setEmployeeCode("EMP001");
        employee.setFullName("John Doe");
        employee.setStatus("ACTIVE");
        employeeRepository.save(employee);

        Optional<Employee> found = employeeRepository.findByEmployeeCode("EMP001");
        assertThat(found).isPresent();
        assertThat(found.get().getFullName()).isEqualTo("John Doe");
    }

    @Test
    @Transactional
    void findByCompanyIdAndEmployeeCode() {
        Company company = createCompany();

        Employee employee = new Employee();
        employee.setCompanyId(company.getId());
        employee.setEmployeeCode("EMP001");
        employee.setFullName("John Doe");
        employee.setStatus("ACTIVE");
        employeeRepository.save(employee);

        Optional<Employee> found = employeeRepository.findByCompanyIdAndEmployeeCode(company.getId(), "EMP001");
        assertThat(found).isPresent();

        Optional<Employee> notFound = employeeRepository.findByCompanyIdAndEmployeeCode(company.getId(), "EMP999");
        assertThat(notFound).isEmpty();
    }

    @Test
    @Transactional
    void countByCompanyIdAndStatus() {
        Company company = createCompany();

        Employee active = new Employee();
        active.setCompanyId(company.getId());
        active.setEmployeeCode("EMP001");
        active.setFullName("John Doe");
        active.setStatus("ACTIVE");
        employeeRepository.save(active);

        Employee inactive = new Employee();
        inactive.setCompanyId(company.getId());
        inactive.setEmployeeCode("EMP002");
        inactive.setFullName("Jane Doe");
        inactive.setStatus("INACTIVE");
        employeeRepository.save(inactive);

        long activeCount = employeeRepository.countByCompanyIdAndStatus(company.getId(), "ACTIVE");
        assertThat(activeCount).isEqualTo(1);

        long inactiveCount = employeeRepository.countByCompanyIdAndStatus(company.getId(), "INACTIVE");
        assertThat(inactiveCount).isEqualTo(1);
    }

    @Test
    @Transactional
    void findByCompanyIdPaginated() {
        Company company = createCompany();

        for (int i = 1; i <= 3; i++) {
            Employee employee = new Employee();
            employee.setCompanyId(company.getId());
            employee.setEmployeeCode("EMP" + String.format("%03d", i));
            employee.setFullName("Employee " + i);
            employee.setStatus("ACTIVE");
            employeeRepository.save(employee);
        }

        Page<Employee> page = employeeRepository.findByCompanyId(company.getId(), PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent()).hasSize(3);
    }
}
