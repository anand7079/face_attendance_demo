package com.mashcod.attendance.employee;

import com.mashcod.attendance.employee.dto.CreateEmployeeRequest;
import com.mashcod.attendance.employee.dto.EmployeeResponse;
import com.mashcod.attendance.employee.dto.EmployeeSummaryResponse;
import com.mashcod.attendance.employee.dto.UpdateEmployeeRequest;
import com.mashcod.attendance.persistence.entity.AppUser;
import com.mashcod.attendance.persistence.entity.Company;
import com.mashcod.attendance.persistence.entity.Employee;
import com.mashcod.attendance.persistence.repository.AppUserRepository;
import com.mashcod.attendance.persistence.repository.CompanyRepository;
import com.mashcod.attendance.persistence.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class EmployeeServiceTest {

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    private Company createCompany(String code) {
        Company company = new Company();
        company.setName("Test Company " + code);
        company.setCode(code);
        company.setStatus("ACTIVE");
        return companyRepository.save(company);
    }

    private AppUser createAdminUser(Company company, String email) {
        AppUser user = new AppUser();
        user.setCompanyId(company.getId());
        user.setEmail(email);
        user.setPasswordHash("$2a$10$hashedpassword");
        user.setRole("ADMIN");
        user.setStatus("ACTIVE");
        return appUserRepository.save(user);
    }

    private CreateEmployeeRequest createRequest(String employeeCode, String fullName) {
        CreateEmployeeRequest request = new CreateEmployeeRequest();
        request.setEmployeeCode(employeeCode);
        request.setFullName(fullName);
        request.setDepartment("Engineering");
        request.setDesignation("Developer");
        request.setJoiningDate(LocalDate.of(2024, 1, 15));
        return request;
    }

    @Test
    @Transactional
    void createEmployeeSuccess() {
        Company company = createCompany("TST001");
        AppUser admin = createAdminUser(company, "admin@test.com");

        CreateEmployeeRequest request = createRequest("EMP001", "John Doe");
        EmployeeResponse response = employeeService.createEmployee(request, admin.getEmail(), company.getId());

        assertThat(response.getId()).isNotNull();
        assertThat(response.getEmployeeCode()).isEqualTo("EMP001");
        assertThat(response.getFullName()).isEqualTo("John Doe");
        assertThat(response.getStatus()).isEqualTo("ACTIVE");
        assertThat(response.isActive()).isTrue();
    }

    @Test
    @Transactional
    void createEmployeeDuplicateCodeRejected() {
        Company company = createCompany("TST002");
        AppUser admin = createAdminUser(company, "admin@test.com");

        employeeService.createEmployee(createRequest("EMP001", "John Doe"), admin.getEmail(), company.getId());

        assertThatThrownBy(() -> employeeService.createEmployee(
                createRequest("EMP001", "Jane Doe"), admin.getEmail(), company.getId()))
                .isInstanceOf(EmployeeCodeAlreadyExistsException.class);
    }

    @Test
    @Transactional
    void createEmployeeActiveLimitReached() {
        Company company = createCompany("TST003");
        AppUser admin = createAdminUser(company, "admin@test.com");

        for (int i = 1; i <= 10; i++) {
            employeeService.createEmployee(createRequest("EMP" + String.format("%03d", i), "Employee " + i),
                    admin.getEmail(), company.getId());
        }

        assertThatThrownBy(() -> employeeService.createEmployee(
                createRequest("EMP011", "Employee 11"), admin.getEmail(), company.getId()))
                .isInstanceOf(ActiveEmployeeLimitReachedException.class);
    }

    @Test
    @Transactional
    void createInactiveEmployeeWhenLimitReached() {
        Company company = createCompany("TST004");
        AppUser admin = createAdminUser(company, "admin@test.com");

        for (int i = 1; i <= 10; i++) {
            employeeService.createEmployee(createRequest("EMP" + String.format("%03d", i), "Employee " + i),
                    admin.getEmail(), company.getId());
        }

        // All creations are ACTIVE; 11th active employee should be rejected
        assertThatThrownBy(() -> employeeService.createEmployee(
                createRequest("EMP011", "Employee 11"), admin.getEmail(), company.getId()))
                .isInstanceOf(ActiveEmployeeLimitReachedException.class);
    }

    @Test
    @Transactional
    void listEmployeesPaginated() {
        Company company = createCompany("TST005");
        AppUser admin = createAdminUser(company, "admin@test.com");

        for (int i = 1; i <= 5; i++) {
            employeeService.createEmployee(createRequest("EMP" + String.format("%03d", i), "Employee " + i),
                    admin.getEmail(), company.getId());
        }

        Page<EmployeeSummaryResponse> page = employeeService.listEmployees(0, 10, null, null, company.getId());
        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getContent()).hasSize(5);
    }

    @Test
    @Transactional
    void listEmployeesActiveFilter() {
        Company company = createCompany("TST006");
        AppUser admin = createAdminUser(company, "admin@test.com");

        employeeService.createEmployee(createRequest("EMP001", "Active Employee"), admin.getEmail(), company.getId());
        EmployeeResponse inactive = employeeService.createEmployee(createRequest("EMP002", "Inactive Employee"), admin.getEmail(), company.getId());
        employeeService.deactivateEmployee(inactive.getId(), admin.getEmail(), company.getId());

        Page<EmployeeSummaryResponse> activePage = employeeService.listEmployees(0, 10, null, true, company.getId());
        assertThat(activePage.getTotalElements()).isEqualTo(1);
        assertThat(activePage.getContent().get(0).getEmployeeCode()).isEqualTo("EMP001");

        Page<EmployeeSummaryResponse> inactivePage = employeeService.listEmployees(0, 10, null, false, company.getId());
        assertThat(inactivePage.getTotalElements()).isEqualTo(1);
        assertThat(inactivePage.getContent().get(0).getEmployeeCode()).isEqualTo("EMP002");
    }

    @Test
    @Transactional
    void getEmployeeById() {
        Company company = createCompany("TST007");
        AppUser admin = createAdminUser(company, "admin@test.com");

        EmployeeResponse created = employeeService.createEmployee(createRequest("EMP001", "John Doe"), admin.getEmail(), company.getId());

        EmployeeResponse found = employeeService.getEmployee(created.getId(), company.getId());
        assertThat(found.getEmployeeCode()).isEqualTo("EMP001");
        assertThat(found.getFullName()).isEqualTo("John Doe");
    }

    @Test
    @Transactional
    void getEmployeeNotFoundInOtherCompany() {
        Company company1 = createCompany("TST008");
        Company company2 = createCompany("TST009");
        AppUser admin = createAdminUser(company1, "admin@test.com");

        EmployeeResponse created = employeeService.createEmployee(createRequest("EMP001", "John Doe"), admin.getEmail(), company1.getId());

        assertThatThrownBy(() -> employeeService.getEmployee(created.getId(), company2.getId()))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    @Transactional
    void updateEmployee() {
        Company company = createCompany("TST010");
        AppUser admin = createAdminUser(company, "admin@test.com");

        EmployeeResponse created = employeeService.createEmployee(createRequest("EMP001", "John Doe"), admin.getEmail(), company.getId());

        UpdateEmployeeRequest update = new UpdateEmployeeRequest();
        update.setFullName("John Smith");
        update.setDepartment("Product");
        update.setDesignation("Lead Developer");
        update.setJoiningDate(LocalDate.of(2023, 6, 1));

        EmployeeResponse updated = employeeService.updateEmployee(created.getId(), update, admin.getEmail(), company.getId());
        assertThat(updated.getFullName()).isEqualTo("John Smith");
        assertThat(updated.getDepartment()).isEqualTo("Product");
        assertThat(updated.getDesignation()).isEqualTo("Lead Developer");
        assertThat(updated.getJoiningDate()).isEqualTo(LocalDate.of(2023, 6, 1));
    }

    @Test
    @Transactional
    void deactivateEmployee() {
        Company company = createCompany("TST011");
        AppUser admin = createAdminUser(company, "admin@test.com");

        EmployeeResponse created = employeeService.createEmployee(createRequest("EMP001", "John Doe"), admin.getEmail(), company.getId());
        assertThat(created.isActive()).isTrue();

        EmployeeResponse deactivated = employeeService.deactivateEmployee(created.getId(), admin.getEmail(), company.getId());
        assertThat(deactivated.getStatus()).isEqualTo("INACTIVE");
        assertThat(deactivated.isActive()).isFalse();
    }

    @Test
    @Transactional
    void deactivateEmployeeIdempotent() {
        Company company = createCompany("TST012");
        AppUser admin = createAdminUser(company, "admin@test.com");

        EmployeeResponse created = employeeService.createEmployee(createRequest("EMP001", "John Doe"), admin.getEmail(), company.getId());
        employeeService.deactivateEmployee(created.getId(), admin.getEmail(), company.getId());

        EmployeeResponse deactivatedAgain = employeeService.deactivateEmployee(created.getId(), admin.getEmail(), company.getId());
        assertThat(deactivatedAgain.getStatus()).isEqualTo("INACTIVE");
    }

    @Test
    @Transactional
    void activateEmployee() {
        Company company = createCompany("TST013");
        AppUser admin = createAdminUser(company, "admin@test.com");

        EmployeeResponse created = employeeService.createEmployee(createRequest("EMP001", "John Doe"), admin.getEmail(), company.getId());
        employeeService.deactivateEmployee(created.getId(), admin.getEmail(), company.getId());

        EmployeeResponse activated = employeeService.activateEmployee(created.getId(), admin.getEmail(), company.getId());
        assertThat(activated.getStatus()).isEqualTo("ACTIVE");
        assertThat(activated.isActive()).isTrue();
    }

    @Test
    @Transactional
    void activateEmployeeAlreadyActiveIdempotent() {
        Company company = createCompany("TST014");
        AppUser admin = createAdminUser(company, "admin@test.com");

        EmployeeResponse created = employeeService.createEmployee(createRequest("EMP001", "John Doe"), admin.getEmail(), company.getId());
        EmployeeResponse activated = employeeService.activateEmployee(created.getId(), admin.getEmail(), company.getId());
        assertThat(activated.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    @Transactional
    void activateEmployeeLimitReached() {
        Company company = createCompany("TST015");
        AppUser admin = createAdminUser(company, "admin@test.com");

        EmployeeResponse firstResponse = employeeService.createEmployee(createRequest("EMP001", "Employee 1"),
                admin.getEmail(), company.getId());
        UUID firstEmployeeId = firstResponse.getId();

        for (int i = 2; i <= 10; i++) {
            employeeService.createEmployee(createRequest("EMP" + String.format("%03d", i), "Employee " + i),
                    admin.getEmail(), company.getId());
        }

        employeeService.deactivateEmployee(firstEmployeeId, admin.getEmail(), company.getId());

        employeeService.createEmployee(createRequest("EMP011", "Employee 11"),
                admin.getEmail(), company.getId());

        assertThatThrownBy(() -> employeeService.activateEmployee(firstEmployeeId, admin.getEmail(), company.getId()))
                .isInstanceOf(ActiveEmployeeLimitReachedException.class);
    }

    @Test
    @Transactional
    void companyScopingEnforced() {
        Company company1 = createCompany("TST016");
        Company company2 = createCompany("TST017");
        AppUser admin1 = createAdminUser(company1, "admin1@test.com");
        AppUser admin2 = createAdminUser(company2, "admin2@test.com");

        employeeService.createEmployee(createRequest("EMP001", "Company1 Employee"), admin1.getEmail(), company1.getId());
        employeeService.createEmployee(createRequest("EMP001", "Company2 Employee"), admin2.getEmail(), company2.getId());

        Page<EmployeeSummaryResponse> page1 = employeeService.listEmployees(0, 10, null, null, company1.getId());
        assertThat(page1.getTotalElements()).isEqualTo(1);
        assertThat(page1.getContent().get(0).getFullName()).isEqualTo("Company1 Employee");

        Page<EmployeeSummaryResponse> page2 = employeeService.listEmployees(0, 10, null, null, company2.getId());
        assertThat(page2.getTotalElements()).isEqualTo(1);
        assertThat(page2.getContent().get(0).getFullName()).isEqualTo("Company2 Employee");
    }
}
