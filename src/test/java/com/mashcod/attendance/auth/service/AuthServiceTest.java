package com.mashcod.attendance.auth.service;

import com.mashcod.attendance.auth.dto.AuthUserResponse;
import com.mashcod.attendance.auth.dto.LoginRequest;
import com.mashcod.attendance.auth.dto.LoginResponse;
import com.mashcod.attendance.persistence.entity.AppUser;
import com.mashcod.attendance.persistence.entity.Company;
import com.mashcod.attendance.persistence.repository.AppUserRepository;
import com.mashcod.attendance.persistence.repository.CompanyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Company createCompany() {
        Company company = new Company();
        company.setName("Test Company");
        company.setCode("TEST001");
        company.setStatus("ACTIVE");
        return companyRepository.save(company);
    }

    private AppUser createActiveUser(Company company, String email, String role, String rawPassword) {
        AppUser user = new AppUser();
        user.setCompanyId(company.getId());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setStatus("ACTIVE");
        return appUserRepository.save(user);
    }

    private AppUser createInactiveUser(Company company, String email, String role, String rawPassword) {
        AppUser user = new AppUser();
        user.setCompanyId(company.getId());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setStatus("INACTIVE");
        return appUserRepository.save(user);
    }

    @Test
    @Transactional
    void loginWithValidCredentialsReturnsToken() {
        Company company = createCompany();
        createActiveUser(company, "admin@example.com", "ADMIN", "Password123!");

        LoginRequest request = new LoginRequest();
        request.setEmail("admin@example.com");
        request.setPassword("Password123!");

        LoginResponse response = authService.login(request);

        assertThat(response.getAccessToken()).isNotBlank();
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(900);
        assertThat(response.getUser().getEmail()).isEqualTo("admin@example.com");
        assertThat(response.getUser().getRole()).isEqualTo("ADMIN");
    }

    @Test
    @Transactional
    void loginWithWrongPasswordThrows() {
        Company company = createCompany();
        createActiveUser(company, "admin@example.com", "ADMIN", "Password123!");

        LoginRequest request = new LoginRequest();
        request.setEmail("admin@example.com");
        request.setPassword("WrongPassword!");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(AuthService.InvalidCredentialsException.class);
    }

    @Test
    @Transactional
    void loginWithUnknownEmailThrows() {
        Company company = createCompany();
        createActiveUser(company, "admin@example.com", "ADMIN", "Password123!");

        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@example.com");
        request.setPassword("Password123!");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(AuthService.InvalidCredentialsException.class);
    }

    @Test
    @Transactional
    void loginWithInactiveAccountThrows() {
        Company company = createCompany();
        createInactiveUser(company, "admin@example.com", "ADMIN", "Password123!");

        LoginRequest request = new LoginRequest();
        request.setEmail("admin@example.com");
        request.setPassword("Password123!");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(AuthService.InvalidCredentialsException.class);
    }

    @Test
    @Transactional
    void getCurrentUserReturnsSafeFields() {
        Company company = createCompany();
        AppUser user = createActiveUser(company, "employee@example.com", "EMPLOYEE", "Password123!");

        AuthUserResponse response = authService.getCurrentUser("employee@example.com");

        assertThat(response.getId()).isEqualTo(user.getId());
        assertThat(response.getEmail()).isEqualTo("employee@example.com");
        assertThat(response.getRole()).isEqualTo("EMPLOYEE");
        assertThat(response.getCompanyId()).isEqualTo(company.getId().toString());
    }

    @Test
    @Transactional
    void getCurrentUserUnknownEmailThrows() {
        assertThatThrownBy(() -> authService.getCurrentUser("nonexistent@example.com"))
                .isInstanceOf(AuthService.InvalidCredentialsException.class);
    }
}
