package com.mashcod.attendance.face.service;

import com.mashcod.attendance.face.client.FaceVerificationClient;
import com.mashcod.attendance.face.client.dto.EmbeddingResponse;
import com.mashcod.attendance.face.exception.EmployeeNotEnrolledException;
import com.mashcod.attendance.employee.EmployeeNotFoundException;
import com.mashcod.attendance.persistence.entity.AppUser;
import com.mashcod.attendance.persistence.entity.Company;
import com.mashcod.attendance.persistence.entity.Employee;
import com.mashcod.attendance.persistence.entity.FaceProfile;
import com.mashcod.attendance.persistence.repository.AppUserRepository;
import com.mashcod.attendance.persistence.repository.CompanyRepository;
import com.mashcod.attendance.persistence.repository.EmployeeRepository;
import com.mashcod.attendance.persistence.repository.FaceProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeFaceEnrollmentServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private FaceProfileRepository faceProfileRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private FaceVerificationClient faceVerificationClient;

    @Mock
    private FaceEncryptionService faceEncryptionService;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private EmployeeFaceEnrollmentService enrollmentService;

    @Test
    void enrollFaceEmployeeNotFound() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        when(employeeRepository.findByIdAndCompanyId(employeeId, companyId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.enrollFace(
                employeeId, companyId,
                new byte[]{1, 2, 3}, "face.jpg", "image/jpeg", "admin@test.com"))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void enrollFaceEmptyEmbeddingRejected() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        Employee employee = new Employee();
        employee.setId(employeeId);
        employee.setCompanyId(companyId);
        employee.setEmployeeCode("EMP001");
        employee.setFullName("John Doe");
        employee.setStatus("ACTIVE");

        when(employeeRepository.findByIdAndCompanyId(employeeId, companyId))
                .thenReturn(Optional.of(employee));

        EmbeddingResponse empty = new EmbeddingResponse();
        empty.setEmbedding(List.of());
        when(faceVerificationClient.generateEmbedding(any(byte[].class), any(String.class), any(String.class)))
                .thenReturn(empty);

        assertThatThrownBy(() -> enrollmentService.enrollFace(
                employeeId, companyId,
                new byte[]{1, 2, 3}, "face.jpg", "image/jpeg", "admin@test.com"))
                .isInstanceOf(com.mashcod.attendance.face.exception.FaceServiceException.class);
    }

    @Test
    void getActiveFaceProfileNotEnrolled() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        Employee employee = new Employee();
        employee.setId(employeeId);
        employee.setCompanyId(companyId);
        employee.setEmployeeCode("EMP002");
        employee.setFullName("Bob Smith");
        employee.setStatus("ACTIVE");

        when(employeeRepository.findByIdAndCompanyId(employeeId, companyId))
                .thenReturn(Optional.of(employee));
        when(faceProfileRepository.findByEmployeeIdAndStatus(employeeId, "ACTIVE"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.getActiveFaceProfile(employeeId, companyId))
                .isInstanceOf(EmployeeNotEnrolledException.class);
    }

    @Test
    void deactivateFaceNotEnrolled() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        when(faceProfileRepository.findByEmployeeIdAndStatus(employeeId, "ACTIVE"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.deactivateFace(
                employeeId, companyId, "admin@test.com"))
                .isInstanceOf(EmployeeNotEnrolledException.class);
    }

    @Test
    void deactivateFaceSuccess() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        Employee employee = new Employee();
        employee.setId(employeeId);
        employee.setCompanyId(companyId);
        employee.setEmployeeCode("EMP003");
        employee.setFullName("Alice Brown");
        employee.setStatus("ACTIVE");

        FaceProfile profile = new FaceProfile();
        profile.setId(UUID.randomUUID());
        profile.setCompanyId(companyId);
        profile.setEmployeeId(employeeId);
        profile.setStatus("ACTIVE");

        when(faceProfileRepository.findByEmployeeIdAndStatus(employeeId, "ACTIVE"))
                .thenReturn(Optional.of(profile));
        when(employeeRepository.findByIdAndCompanyId(employeeId, companyId))
                .thenReturn(Optional.of(employee));
        when(faceProfileRepository.save(profile)).thenReturn(profile);

        enrollmentService.deactivateFace(employeeId, companyId, "admin@test.com");

        assertThat(profile.getStatus()).isEqualTo("INACTIVE");
        verify(faceProfileRepository).save(profile);
        verify(jdbcTemplate).update(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq(companyId),
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq("FACE_PROFILE"),
                org.mockito.ArgumentMatchers.any(UUID.class),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq("{}")
        );
    }
}
