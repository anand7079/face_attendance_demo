package com.mashcod.attendance.persistence.repository;

import com.mashcod.attendance.persistence.entity.AttendanceEvent;
import com.mashcod.attendance.persistence.entity.Company;
import com.mashcod.attendance.persistence.entity.Employee;
import com.mashcod.attendance.persistence.entity.Office;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AttendanceEventRepositoryTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private OfficeRepository officeRepository;

    @Autowired
    private AttendanceEventRepository attendanceEventRepository;

    private Company createCompany() {
        Company company = new Company();
        company.setName("MASHCOD Demo");
        company.setCode("MASH001");
        company.setStatus("ACTIVE");
        return companyRepository.save(company);
    }

    private Employee createEmployee(Company company) {
        Employee employee = new Employee();
        employee.setCompanyId(company.getId());
        employee.setEmployeeCode("EMP001");
        employee.setFullName("John Doe");
        employee.setStatus("ACTIVE");
        return employeeRepository.save(employee);
    }

    private Office createOffice(Company company) {
        Office office = new Office();
        office.setCompanyId(company.getId());
        office.setOfficeName("Head Office");
        office.setLatitude(new BigDecimal("28.6139"));
        office.setLongitude(new BigDecimal("77.2090"));
        office.setAllowedRadiusMeters(100);
        office.setMaxGpsAccuracyMeters(50);
        office.setTimezone("Asia/Kolkata");
        office.setActive(true);
        return officeRepository.save(office);
    }

    @Test
    @Transactional
    void saveAndFindAttendanceEvent() {
        Company company = createCompany();
        Employee employee = createEmployee(company);
        Office office = createOffice(company);

        AttendanceEvent event = new AttendanceEvent();
        event.setCompanyId(company.getId());
        event.setEmployeeId(employee.getId());
        event.setOfficeId(office.getId());
        event.setEventType("CHECK_IN");
        event.setEventTime(OffsetDateTime.now());
        event.setLatitude(new BigDecimal("28.6139"));
        event.setLongitude(new BigDecimal("77.2090"));
        event.setGpsAccuracyMeters(new BigDecimal("10.5"));
        event.setDistanceFromOfficeMeters(new BigDecimal("5.2"));
        event.setFaceMatch(true);
        event.setFaceMatchScore(new BigDecimal("0.95"));
        event.setIdempotencyKey(UUID.randomUUID().toString());
        event.setSource("MOBILE_WEB");

        AttendanceEvent saved = attendanceEventRepository.save(event);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEventType()).isEqualTo("CHECK_IN");
        assertThat(saved.getFaceMatch()).isTrue();

        Optional<AttendanceEvent> found = attendanceEventRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getIdempotencyKey()).isEqualTo(event.getIdempotencyKey());
    }

    @Test
    @Transactional
    void findByIdempotencyKey() {
        Company company = createCompany();
        Employee employee = createEmployee(company);

        String idempotencyKey = UUID.randomUUID().toString();
        AttendanceEvent event = new AttendanceEvent();
        event.setCompanyId(company.getId());
        event.setEmployeeId(employee.getId());
        event.setEventType("CHECK_IN");
        event.setEventTime(OffsetDateTime.now());
        event.setFaceMatch(true);
        event.setIdempotencyKey(idempotencyKey);
        event.setSource("MOBILE_WEB");

        attendanceEventRepository.save(event);

        Optional<AttendanceEvent> found = attendanceEventRepository.findByIdempotencyKey(idempotencyKey);
        assertThat(found).isPresent();
        assertThat(found.get().getEventType()).isEqualTo("CHECK_IN");
    }

    @Test
    @Transactional
    void findByIdempotencyKeyNotFound() {
        Optional<AttendanceEvent> found = attendanceEventRepository.findByIdempotencyKey("nonexistent-key");
        assertThat(found).isEmpty();
    }

    @Test
    @Transactional
    void findByCompanyIdPaginated() {
        Company company = createCompany();
        Employee employee = createEmployee(company);

        for (int i = 1; i <= 3; i++) {
            AttendanceEvent event = new AttendanceEvent();
            event.setCompanyId(company.getId());
            event.setEmployeeId(employee.getId());
            event.setEventType("CHECK_IN");
            event.setEventTime(OffsetDateTime.now());
            event.setFaceMatch(true);
            event.setIdempotencyKey(UUID.randomUUID().toString());
            event.setSource("MOBILE_WEB");
            attendanceEventRepository.save(event);
        }

        Page<AttendanceEvent> page = attendanceEventRepository.findByCompanyId(company.getId(), PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent()).hasSize(3);
    }

    @Test
    @Transactional
    void findByCompanyIdAndEmployeeIdOrderByEventTimeDesc() {
        Company company = createCompany();
        Employee employee = createEmployee(company);

        for (int i = 1; i <= 2; i++) {
            AttendanceEvent event = new AttendanceEvent();
            event.setCompanyId(company.getId());
            event.setEmployeeId(employee.getId());
            event.setEventType("CHECK_IN");
            event.setEventTime(OffsetDateTime.now());
            event.setFaceMatch(true);
            event.setIdempotencyKey(UUID.randomUUID().toString());
            event.setSource("MOBILE_WEB");
            attendanceEventRepository.save(event);
        }

        Page<AttendanceEvent> page = attendanceEventRepository.findByCompanyIdAndEmployeeIdOrderByEventTimeDesc(
                company.getId(), employee.getId(), PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(2);
    }
}
