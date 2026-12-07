package com.mashcod.attendance.security.bootstrap;

import com.mashcod.attendance.persistence.entity.AppUser;
import com.mashcod.attendance.persistence.entity.Company;
import com.mashcod.attendance.persistence.repository.AppUserRepository;
import com.mashcod.attendance.persistence.repository.CompanyRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Profile("!test")
public class AdminBootstrapRunner implements CommandLineRunner {

    private final CompanyRepository companyRepository;
    private final AppUserRepository appUserRepository;
    private final Environment environment;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapRunner(CompanyRepository companyRepository,
                                AppUserRepository appUserRepository,
                                Environment environment,
                                PasswordEncoder passwordEncoder) {
        this.companyRepository = companyRepository;
        this.appUserRepository = appUserRepository;
        this.environment = environment;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String adminEmail = environment.getProperty("ADMIN_BOOTSTRAP_EMAIL");
        String password = environment.getProperty("ADMIN_BOOTSTRAP_PASSWORD");
        String adminRole = environment.getProperty("ADMIN_BOOTSTRAP_ROLE", "ADMIN");

        if (adminEmail == null || password == null) {
            return;
        }

        Optional<Company> existingCompany = companyRepository.findByCode("MASH001");
        Company company;
        if (existingCompany.isPresent()) {
            company = existingCompany.get();
        } else {
            company = new Company();
            company.setName("MASHCOD Demo");
            company.setCode("MASH001");
            company.setStatus("ACTIVE");
            company = companyRepository.save(company);
        }

        String normalizedEmail = adminEmail.toLowerCase().trim();
        Optional<AppUser> existingAdmin = appUserRepository.findByCompanyIdAndEmail(company.getId(), normalizedEmail);
        if (existingAdmin.isPresent()) {
            return;
        }

        AppUser admin = new AppUser();
        admin.setCompanyId(company.getId());
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(adminRole);
        admin.setStatus("ACTIVE");

        appUserRepository.save(admin);
    }
}
