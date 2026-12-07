package com.mashcod.attendance.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "attendance_events", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"company_id", "employee_id", "idempotency_key"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "office_id")
    private UUID officeId;

    @Column(name = "event_type", length = 20, nullable = false)
    private String eventType;

    @Column(name = "event_time", nullable = false)
    private OffsetDateTime eventTime;

    @Column(name = "latitude", precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "gps_accuracy_meters", precision = 8, scale = 2)
    private BigDecimal gpsAccuracyMeters;

    @Column(name = "distance_from_office_meters", precision = 10, scale = 2)
    private BigDecimal distanceFromOfficeMeters;

    @Column(name = "face_match", nullable = false)
    private Boolean faceMatch;

    @Column(name = "face_match_score", precision = 8, scale = 5)
    private BigDecimal faceMatchScore;

    @Column(name = "verification_reference", length = 100)
    private String verificationReference;

    @Column(name = "idempotency_key", length = 100, nullable = false)
    private String idempotencyKey;

    @Column(name = "source", length = 20, nullable = false)
    private String source;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;
}
