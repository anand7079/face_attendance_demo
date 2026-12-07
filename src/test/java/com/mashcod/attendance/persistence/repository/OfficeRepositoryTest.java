package com.mashcod.attendance.persistence.repository;

import com.mashcod.attendance.persistence.entity.Company;
import com.mashcod.attendance.persistence.entity.Office;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class OfficeRepositoryTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private OfficeRepository officeRepository;

    private Company createCompany() {
        Company company = new Company();
        company.setName("MASHCOD Demo");
        company.setCode("MASH001");
        company.setStatus("ACTIVE");
        return companyRepository.save(company);
    }

    @Test
    @Transactional
    void saveAndFindOffice() {
        Company company = createCompany();

        Office office = new Office();
        office.setCompanyId(company.getId());
        office.setOfficeName("Head Office");
        office.setLatitude(new BigDecimal("28.6139"));
        office.setLongitude(new BigDecimal("77.2090"));
        office.setAllowedRadiusMeters(100);
        office.setMaxGpsAccuracyMeters(50);
        office.setTimezone("Asia/Kolkata");
        office.setActive(true);

        Office saved = officeRepository.save(office);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getOfficeName()).isEqualTo("Head Office");

        Optional<Office> found = officeRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getActive()).isTrue();
    }

    @Test
    @Transactional
    void findByCompanyIdAndActiveTrue() {
        Company company = createCompany();

        Office activeOffice = new Office();
        activeOffice.setCompanyId(company.getId());
        activeOffice.setOfficeName("Active Office");
        activeOffice.setLatitude(new BigDecimal("28.6139"));
        activeOffice.setLongitude(new BigDecimal("77.2090"));
        activeOffice.setAllowedRadiusMeters(100);
        activeOffice.setMaxGpsAccuracyMeters(50);
        activeOffice.setTimezone("Asia/Kolkata");
        activeOffice.setActive(true);
        officeRepository.save(activeOffice);

        Office inactiveOffice = new Office();
        inactiveOffice.setCompanyId(company.getId());
        inactiveOffice.setOfficeName("Inactive Office");
        inactiveOffice.setLatitude(new BigDecimal("28.6139"));
        inactiveOffice.setLongitude(new BigDecimal("77.2090"));
        inactiveOffice.setAllowedRadiusMeters(100);
        inactiveOffice.setMaxGpsAccuracyMeters(50);
        inactiveOffice.setTimezone("Asia/Kolkata");
        inactiveOffice.setActive(false);
        officeRepository.save(inactiveOffice);

        Optional<Office> found = officeRepository.findByCompanyIdAndActiveTrue(company.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getOfficeName()).isEqualTo("Active Office");
    }

    @Test
    @Transactional
    void findByCompanyIdPaginated() {
        Company company = createCompany();

        for (int i = 1; i <= 3; i++) {
            Office office = new Office();
            office.setCompanyId(company.getId());
            office.setOfficeName("Office " + i);
            office.setLatitude(new BigDecimal("28.6139"));
            office.setLongitude(new BigDecimal("77.2090"));
            office.setAllowedRadiusMeters(100);
            office.setMaxGpsAccuracyMeters(50);
            office.setTimezone("Asia/Kolkata");
            office.setActive(true);
            officeRepository.save(office);
        }

        Page<Office> page = officeRepository.findByCompanyId(company.getId(), PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(3);
    }
}
