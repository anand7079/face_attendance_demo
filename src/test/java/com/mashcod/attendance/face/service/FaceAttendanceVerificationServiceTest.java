package com.mashcod.attendance.face.service;

import com.mashcod.attendance.face.client.FaceVerificationClient;
import com.mashcod.attendance.face.client.dto.EmbeddingResponse;
import com.mashcod.attendance.face.client.dto.LivenessCheckResponse;
import com.mashcod.attendance.face.client.dto.LivenessResult;
import com.mashcod.attendance.face.client.dto.VerifyRequest;
import com.mashcod.attendance.face.client.dto.VerifyResponse;
import com.mashcod.attendance.employee.EmployeeNotFoundException;
import com.mashcod.attendance.persistence.entity.AppUser;
import com.mashcod.attendance.persistence.entity.Company;
import com.mashcod.attendance.persistence.entity.Employee;
import com.mashcod.attendance.persistence.entity.FaceProfile;
import com.mashcod.attendance.persistence.entity.Office;
import com.mashcod.attendance.persistence.repository.AppUserRepository;
import com.mashcod.attendance.persistence.repository.AttendanceEventRepository;
import com.mashcod.attendance.persistence.repository.CompanyRepository;
import com.mashcod.attendance.persistence.repository.EmployeeRepository;
import com.mashcod.attendance.persistence.repository.FaceProfileRepository;
import com.mashcod.attendance.persistence.repository.OfficeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FaceAttendanceVerificationServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private FaceProfileRepository faceProfileRepository;

    @Mock
    private OfficeRepository officeRepository;

    @Mock
    private AttendanceEventRepository attendanceEventRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private FaceVerificationClient faceVerificationClient;

    @Mock
    private FaceEncryptionService faceEncryptionService;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private FaceAttendanceVerificationService verificationService;

    @Test
    void verifyAttendanceEmployeeNotFound() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        when(employeeRepository.findByIdAndCompanyId(employeeId, companyId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> verificationService.verifyAttendance(
                employeeId, companyId,
                new byte[]{1, 2, 3}, "face.jpg", "image/jpeg",
                new BigDecimal("28.6139"), new BigDecimal("77.2090"),
                new BigDecimal("10"), "idem-001", "admin@test.com"))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void verifyAttendanceNotEnrolled() {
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
        when(faceProfileRepository.findByEmployeeIdAndStatus(employeeId, "ACTIVE"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> verificationService.verifyAttendance(
                employeeId, companyId,
                new byte[]{1, 2, 3}, "face.jpg", "image/jpeg",
                new BigDecimal("28.6139"), new BigDecimal("77.2090"),
                new BigDecimal("10"), "idem-002", "admin@test.com"))
                .isInstanceOf(com.mashcod.attendance.face.exception.EmployeeNotEnrolledException.class);
    }

    @Test
    void verifyAttendanceSuccess() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID officeId = UUID.randomUUID();
        Employee employee = new Employee();
        employee.setId(employeeId);
        employee.setCompanyId(companyId);
        employee.setEmployeeCode("EMP001");
        employee.setFullName("John Doe");
        employee.setStatus("ACTIVE");

        Office office = new Office();
        office.setId(officeId);
        office.setCompanyId(companyId);
        office.setLatitude(new BigDecimal("28.6139"));
        office.setLongitude(new BigDecimal("77.2090"));
        office.setAllowedRadiusMeters(100);
        office.setMaxGpsAccuracyMeters(50);

        FaceProfile profile = new FaceProfile();
        profile.setEmployeeId(employeeId);
        profile.setEmbeddingCiphertext("encrypted");
        profile.setModelName("sface");
        profile.setModelVersion("2021dec");

        when(employeeRepository.findByIdAndCompanyId(employeeId, companyId))
                .thenReturn(Optional.of(employee));
        when(faceProfileRepository.findByEmployeeIdAndStatus(employeeId, "ACTIVE"))
                .thenReturn(Optional.of(profile));
        when(officeRepository.findFirstByCompanyId(companyId))
                .thenReturn(Optional.of(office));

        LivenessCheckResponse liveness = new LivenessCheckResponse();
        LivenessResult lr = new LivenessResult();
        lr.setStatus("PASS");
        lr.setReasonCode(null);
        liveness.setLiveness(lr);
        when(faceVerificationClient.checkLiveness(any(byte[].class), any(String.class), any(String.class)))
                .thenReturn(liveness);

        EmbeddingResponse embedding = new EmbeddingResponse();
        embedding.setEmbedding(List.of(0.1, 0.2, 0.3));
        embedding.setModel("sface");
        embedding.setModelVersion("2021dec");
        embedding.setEmbeddingVersion(1);
        embedding.setDimension(3);
        when(faceVerificationClient.generateEmbedding(any(byte[].class), any(String.class), any(String.class)))
                .thenReturn(embedding);

        when(faceEncryptionService.decrypt("encrypted")).thenReturn("[0.1, 0.2, 0.3]");

        VerifyResponse verifyResponse = new VerifyResponse();
        verifyResponse.setMatch(true);
        verifyResponse.setSimilarity(0.95);
        verifyResponse.setModel("sface");
        verifyResponse.setModelVersion("2021dec");
        when(faceVerificationClient.verifyEmbeddings(any(VerifyRequest.class)))
                .thenReturn(verifyResponse);

        when(attendanceEventRepository.findByIdempotencyKey("idem-003"))
                .thenReturn(Optional.empty());

        FaceAttendanceVerificationService.VerificationResult result = verificationService.verifyAttendance(
                employeeId, companyId,
                new byte[]{1, 2, 3}, "face.jpg", "image/jpeg",
                new BigDecimal("28.6139"), new BigDecimal("77.2090"),
                new BigDecimal("10"), "idem-003", "admin@test.com");

        assertThat(result.status()).isEqualTo("VERIFIED");
        assertThat(result.faceMatch()).isTrue();
        assertThat(result.similarity()).isEqualTo(0.95);
    }

    @Test
    void verifyAttendanceOutsideGeofenceRejected() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID officeId = UUID.randomUUID();
        Employee employee = new Employee();
        employee.setId(employeeId);
        employee.setCompanyId(companyId);
        employee.setEmployeeCode("EMP002");
        employee.setFullName("Jane Doe");
        employee.setStatus("ACTIVE");

        Office office = new Office();
        office.setId(officeId);
        office.setCompanyId(companyId);
        office.setLatitude(new BigDecimal("28.6139"));
        office.setLongitude(new BigDecimal("77.2090"));
        office.setAllowedRadiusMeters(100);
        office.setMaxGpsAccuracyMeters(50);

        FaceProfile profile = new FaceProfile();
        profile.setEmployeeId(employeeId);
        profile.setEmbeddingCiphertext("encrypted");
        profile.setModelName("sface");
        profile.setModelVersion("2021dec");

        when(employeeRepository.findByIdAndCompanyId(employeeId, companyId))
                .thenReturn(Optional.of(employee));
        when(faceProfileRepository.findByEmployeeIdAndStatus(employeeId, "ACTIVE"))
                .thenReturn(Optional.of(profile));
        when(officeRepository.findFirstByCompanyId(companyId))
                .thenReturn(Optional.of(office));

        LivenessCheckResponse liveness = new LivenessCheckResponse();
        LivenessResult lr = new LivenessResult();
        lr.setStatus("PASS");
        liveness.setLiveness(lr);
        when(faceVerificationClient.checkLiveness(any(byte[].class), any(String.class), any(String.class)))
                .thenReturn(liveness);

        EmbeddingResponse embedding = new EmbeddingResponse();
        embedding.setEmbedding(List.of(0.1, 0.2, 0.3));
        embedding.setModel("sface");
        embedding.setModelVersion("2021dec");
        embedding.setEmbeddingVersion(1);
        embedding.setDimension(3);
        when(faceVerificationClient.generateEmbedding(any(byte[].class), any(String.class), any(String.class)))
                .thenReturn(embedding);

        when(faceEncryptionService.decrypt("encrypted")).thenReturn("[0.1, 0.2, 0.3]");

        VerifyResponse verifyResponse = new VerifyResponse();
        verifyResponse.setMatch(true);
        verifyResponse.setSimilarity(0.95);
        when(faceVerificationClient.verifyEmbeddings(any(VerifyRequest.class)))
                .thenReturn(verifyResponse);

        when(attendanceEventRepository.findByIdempotencyKey("idem-004"))
                .thenReturn(Optional.empty());

        FaceAttendanceVerificationService.VerificationResult result = verificationService.verifyAttendance(
                employeeId, companyId,
                new byte[]{1, 2, 3}, "face.jpg", "image/jpeg",
                new BigDecimal("28.7"), new BigDecimal("77.3"),
                new BigDecimal("10"), "idem-004", "admin@test.com");

        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(result.reasonCode()).isEqualTo("OUTSIDE_GEOFENCE");
    }

    @Test
    void verifyAttendanceLivenessFailRejected() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID officeId = UUID.randomUUID();
        Employee employee = new Employee();
        employee.setId(employeeId);
        employee.setCompanyId(companyId);
        employee.setEmployeeCode("EMP003");
        employee.setFullName("Bob Smith");
        employee.setStatus("ACTIVE");

        Office office = new Office();
        office.setId(officeId);
        office.setCompanyId(companyId);
        office.setLatitude(new BigDecimal("28.6139"));
        office.setLongitude(new BigDecimal("77.2090"));
        office.setAllowedRadiusMeters(100);
        office.setMaxGpsAccuracyMeters(50);

        FaceProfile profile = new FaceProfile();
        profile.setEmployeeId(employeeId);
        profile.setEmbeddingCiphertext("encrypted");

        when(employeeRepository.findByIdAndCompanyId(employeeId, companyId))
                .thenReturn(Optional.of(employee));
        when(faceProfileRepository.findByEmployeeIdAndStatus(employeeId, "ACTIVE"))
                .thenReturn(Optional.of(profile));
        when(officeRepository.findFirstByCompanyId(companyId))
                .thenReturn(Optional.of(office));

        LivenessCheckResponse liveness = new LivenessCheckResponse();
        LivenessResult lr = new LivenessResult();
        lr.setStatus("FAIL");
        lr.setReasonCode("SPOOF_DETECTED");
        liveness.setLiveness(lr);
        when(faceVerificationClient.checkLiveness(any(byte[].class), any(String.class), any(String.class)))
                .thenReturn(liveness);

        when(attendanceEventRepository.findByIdempotencyKey("idem-005"))
                .thenReturn(Optional.empty());

        FaceAttendanceVerificationService.VerificationResult result = verificationService.verifyAttendance(
                employeeId, companyId,
                new byte[]{1, 2, 3}, "face.jpg", "image/jpeg",
                new BigDecimal("28.6139"), new BigDecimal("77.2090"),
                new BigDecimal("10"), "idem-005", "admin@test.com");

        assertThat(result.status()).isEqualTo("REJECTED");
        assertThat(result.reasonCode()).isEqualTo("SPOOF_DETECTED");
        verify(faceVerificationClient, never()).generateEmbedding(any(byte[].class), any(String.class), any(String.class));
    }

    @Test
    void verifyAttendanceDuplicateIdempotency() {
        UUID employeeId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        when(attendanceEventRepository.findByIdempotencyKey("idem-dup"))
                .thenReturn(Optional.of(new com.mashcod.attendance.persistence.entity.AttendanceEvent()));

        FaceAttendanceVerificationService.VerificationResult result = verificationService.verifyAttendance(
                employeeId, companyId,
                new byte[]{1, 2, 3}, "face.jpg", "image/jpeg",
                new BigDecimal("28.6139"), new BigDecimal("77.2090"),
                new BigDecimal("10"), "idem-dup", "admin@test.com");

        assertThat(result.status()).isEqualTo("DUPLICATE");
    }
}
