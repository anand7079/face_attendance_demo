package com.mashcod.attendance.face.controller;

import com.mashcod.attendance.face.service.EmployeeFaceEnrollmentService;
import com.mashcod.attendance.security.user.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/face")
@Tag(name = "Face Enrollment", description = "Admin-protected face enrollment APIs")
@SecurityRequirement(name = "bearerAuth")
public class FaceEnrollmentController {

    private final EmployeeFaceEnrollmentService enrollmentService;

    public FaceEnrollmentController(EmployeeFaceEnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @Operation(summary = "Enroll employee face", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Face enrolled successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid capture or validation failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden - ADMIN required"),
            @ApiResponse(responseCode = "404", description = "Employee not found"),
            @ApiResponse(responseCode = "503", description = "Face service unavailable")
    })
    @PostMapping(value = "/enroll/{employeeId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EmployeeFaceEnrollmentService.EnrollmentResult> enrollFace(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Employee UUID") @PathVariable UUID employeeId,
            @Parameter(description = "Face image file") @RequestPart("file") MultipartFile file) throws IOException {
        UUID companyId = UUID.fromString(userDetails.getCompanyId());

        try {
            EmployeeFaceEnrollmentService.EnrollmentResult result = enrollmentService.enrollFace(
                    employeeId, companyId,
                    file.getBytes(), file.getOriginalFilename(), file.getContentType(),
                    userDetails.getUsername());
            return ResponseEntity.ok(result);
        } catch (Exception ex) {
            throw ex;
        }
    }

    @Operation(summary = "Deactivate employee face enrollment", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Face enrollment deactivated"),
            @ApiResponse(responseCode = "403", description = "Forbidden - ADMIN required"),
            @ApiResponse(responseCode = "404", description = "Employee not found or not enrolled")
    })
    @DeleteMapping("/{employeeId}")
    public ResponseEntity<Void> deactivateFace(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Parameter(description = "Employee UUID") @PathVariable UUID employeeId) {
        UUID companyId = UUID.fromString(userDetails.getCompanyId());
        enrollmentService.deactivateFace(employeeId, companyId, userDetails.getUsername());
        return ResponseEntity.ok().build();
    }
}
