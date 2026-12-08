package com.mashcod.attendance.office.controller;

import com.mashcod.attendance.office.OfficeService;
import com.mashcod.attendance.office.dto.OfficeCreateRequest;
import com.mashcod.attendance.office.dto.OfficeResponse;
import com.mashcod.attendance.office.dto.OfficeUpdateRequest;
import com.mashcod.attendance.security.user.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/office")
@Tag(name = "Office Configuration", description = "Admin-protected office configuration APIs")
@SecurityRequirement(name = "bearerAuth")
public class OfficeController {

    private final OfficeService officeService;

    public OfficeController(OfficeService officeService) {
        this.officeService = officeService;
    }

    @Operation(summary = "Create office configuration", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Office created"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden - ADMIN required"),
            @ApiResponse(responseCode = "409", description = "Office already exists for company")
    })
    @PostMapping
    public ResponseEntity<OfficeResponse> createOffice(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody OfficeCreateRequest request) {
        UUID companyId = UUID.fromString(userDetails.getCompanyId());
        OfficeResponse response = officeService.createOffice(request, userDetails.getUsername(), companyId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Retrieve company office configuration", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Office configuration"),
            @ApiResponse(responseCode = "403", description = "Forbidden - ADMIN required"),
            @ApiResponse(responseCode = "404", description = "Office not found for company")
    })
    @GetMapping
    public ResponseEntity<OfficeResponse> getOffice(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        UUID companyId = UUID.fromString(userDetails.getCompanyId());
        OfficeResponse response = officeService.getOffice(companyId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update office configuration", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Office updated"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "403", description = "Forbidden - ADMIN required"),
            @ApiResponse(responseCode = "404", description = "Office not found for company")
    })
    @PutMapping
    public ResponseEntity<OfficeResponse> updateOffice(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody OfficeUpdateRequest request) {
        UUID companyId = UUID.fromString(userDetails.getCompanyId());
        OfficeResponse response = officeService.updateOffice(request, userDetails.getUsername(), companyId);
        return ResponseEntity.ok(response);
    }
}
