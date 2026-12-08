package com.mashcod.attendance.office;

import com.mashcod.attendance.office.dto.OfficeCreateRequest;
import com.mashcod.attendance.office.dto.OfficeResponse;
import com.mashcod.attendance.office.dto.OfficeUpdateRequest;
import com.mashcod.attendance.persistence.entity.Company;
import com.mashcod.attendance.persistence.repository.CompanyRepository;
import com.mashcod.attendance.persistence.repository.OfficeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class OfficeServiceTest {

    @Autowired
    private OfficeService officeService;

    @Autowired
    private OfficeRepository officeRepository;

    @Autowired
    private CompanyRepository companyRepository;

    private Company createCompany(String code) {
        Company company = new Company();
        company.setName("Test Company " + code);
        company.setCode(code);
        company.setStatus("ACTIVE");
        return companyRepository.saveAndFlush(company);
    }

    private OfficeCreateRequest createRequest(String name) {
        OfficeCreateRequest request = new OfficeCreateRequest();
        request.setName(name);
        request.setAddress("123 Test Street, Test City");
        request.setLatitude(new BigDecimal("28.6139"));
        request.setLongitude(new BigDecimal("77.2090"));
        request.setGeofenceRadiusMeters(100);
        request.setMaxGpsAccuracyMeters(50);
        request.setTimeZone("Asia/Kolkata");
        return request;
    }

    @Test
    @Transactional
    void createOfficeSuccess() {
        Company company = createCompany("OFF001");

        OfficeResponse response = officeService.createOffice(createRequest("Main Office"), "admin@test.com", company.getId());

        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("Main Office");
        assertThat(response.getAddress()).isEqualTo("123 Test Street, Test City");
        assertThat(response.getLatitude()).isEqualByComparingTo("28.6139");
        assertThat(response.getLongitude()).isEqualByComparingTo("77.2090");
        assertThat(response.getGeofenceRadiusMeters()).isEqualTo(100);
        assertThat(response.getMaxGpsAccuracyMeters()).isEqualTo(50);
        assertThat(response.getTimeZone()).isEqualTo("Asia/Kolkata");
        assertThat(response.getActive()).isTrue();
    }

    @Test
    @Transactional
    void createOfficeDefaultsApplied() {
        Company company = createCompany("OFF002");

        OfficeCreateRequest request = new OfficeCreateRequest();
        request.setName("Default Office");
        request.setLatitude(new BigDecimal("28.6139"));
        request.setLongitude(new BigDecimal("77.2090"));

        OfficeResponse response = officeService.createOffice(request, "admin@test.com", company.getId());

        assertThat(response.getGeofenceRadiusMeters()).isEqualTo(100);
        assertThat(response.getMaxGpsAccuracyMeters()).isEqualTo(50);
        assertThat(response.getTimeZone()).isEqualTo("Asia/Kolkata");
    }

    @Test
    @Transactional
    void createOfficeDuplicateRejected() {
        Company company = createCompany("OFF003");

        officeService.createOffice(createRequest("First Office"), "admin@test.com", company.getId());

        assertThatThrownBy(() -> officeService.createOffice(
                createRequest("Second Office"), "admin@test.com", company.getId()))
                .isInstanceOf(OfficeAlreadyExistsException.class);
    }

    @Test
    @Transactional
    void getOfficeSuccess() {
        Company company = createCompany("OFF004");

        OfficeResponse created = officeService.createOffice(createRequest("Main Office"), "admin@test.com", company.getId());

        OfficeResponse found = officeService.getOffice(company.getId());
        assertThat(found.getId()).isEqualTo(created.getId());
        assertThat(found.getName()).isEqualTo("Main Office");
    }

    @Test
    @Transactional
    void getOfficeNotFound() {
        Company company = createCompany("OFF005");

        assertThatThrownBy(() -> officeService.getOffice(company.getId()))
                .isInstanceOf(OfficeNotFoundException.class);
    }

    @Test
    @Transactional
    void updateOfficeSuccess() {
        Company company = createCompany("OFF006");

        OfficeResponse created = officeService.createOffice(createRequest("Main Office"), "admin@test.com", company.getId());

        OfficeUpdateRequest update = new OfficeUpdateRequest();
        update.setName("Updated Office");
        update.setAddress("456 New Street");
        update.setLatitude(new BigDecimal("19.0760"));
        update.setLongitude(new BigDecimal("72.8777"));
        update.setGeofenceRadiusMeters(200);
        update.setMaxGpsAccuracyMeters(75);
        update.setTimeZone("Europe/London");

        OfficeResponse updated = officeService.updateOffice(update, "admin@test.com", company.getId());

        assertThat(updated.getName()).isEqualTo("Updated Office");
        assertThat(updated.getAddress()).isEqualTo("456 New Street");
        assertThat(updated.getLatitude()).isEqualByComparingTo("19.0760");
        assertThat(updated.getLongitude()).isEqualByComparingTo("72.8777");
        assertThat(updated.getGeofenceRadiusMeters()).isEqualTo(200);
        assertThat(updated.getMaxGpsAccuracyMeters()).isEqualTo(75);
        assertThat(updated.getTimeZone()).isEqualTo("Europe/London");
    }

    @Test
    @Transactional
    void updateOfficeNotFound() {
        Company company = createCompany("OFF007");

        OfficeUpdateRequest update = new OfficeUpdateRequest();
        update.setName("Updated Office");
        update.setLatitude(new BigDecimal("28.6139"));
        update.setLongitude(new BigDecimal("77.2090"));

        assertThatThrownBy(() -> officeService.updateOffice(update, "admin@test.com", company.getId()))
                .isInstanceOf(OfficeNotFoundException.class);
    }

    @Test
    @Transactional
    void companyScopingEnforced() {
        Company company1 = createCompany("OFF008");
        Company company2 = createCompany("OFF009");

        officeService.createOffice(createRequest("Company1 Office"), "admin@test.com", company1.getId());
        officeService.createOffice(createRequest("Company2 Office"), "admin@test.com", company2.getId());

        OfficeResponse office1 = officeService.getOffice(company1.getId());
        assertThat(office1.getName()).isEqualTo("Company1 Office");

        OfficeResponse office2 = officeService.getOffice(company2.getId());
        assertThat(office2.getName()).isEqualTo("Company2 Office");
    }

    @Test
    @Transactional
    void createOfficeInvalidLatitudeRejected() {
        Company company = createCompany("OFF010");

        OfficeCreateRequest request = createRequest("Bad Office");
        request.setLatitude(new BigDecimal("91"));

        assertThatThrownBy(() -> officeService.createOffice(request, "admin@test.com", company.getId()))
                .isInstanceOf(Exception.class);
    }

    @Test
    @Transactional
    void createOfficeInvalidLongitudeRejected() {
        Company company = createCompany("OFF011");

        OfficeCreateRequest request = createRequest("Bad Office");
        request.setLongitude(new BigDecimal("181"));

        assertThatThrownBy(() -> officeService.createOffice(request, "admin@test.com", company.getId()))
                .isInstanceOf(Exception.class);
    }

    @Test
    @Transactional
    void createOfficeInvalidRadiusRejected() {
        Company company = createCompany("OFF012");

        OfficeCreateRequest request = createRequest("Bad Office");
        request.setGeofenceRadiusMeters(10);

        assertThatThrownBy(() -> officeService.createOffice(request, "admin@test.com", company.getId()))
                .isInstanceOf(Exception.class);
    }
}
