package com.mashcod.attendance.persistence.repository;

import com.mashcod.attendance.persistence.entity.Company;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class CompanyRepositoryTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Test
    @Transactional
    void saveAndFindCompany() {
        Company company = new Company();
        company.setName("MASHCOD Demo");
        company.setCode("MASH001");
        company.setStatus("ACTIVE");

        Company saved = companyRepository.save(company);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("MASHCOD Demo");

        Optional<Company> found = companyRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getCode()).isEqualTo("MASH001");
    }

    @Test
    @Transactional
    void findByCode() {
        Company company = new Company();
        company.setName("MASHCOD Demo");
        company.setCode("MASH001");
        company.setStatus("ACTIVE");
        companyRepository.save(company);

        Optional<Company> found = companyRepository.findByCode("MASH001");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("MASHCOD Demo");
    }

    @Test
    @Transactional
    void findByCodeNotFound() {
        Optional<Company> found = companyRepository.findByCode("NONEXISTENT");
        assertThat(found).isEmpty();
    }
}
