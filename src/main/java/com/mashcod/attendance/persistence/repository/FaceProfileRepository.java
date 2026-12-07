package com.mashcod.attendance.persistence.repository;

import com.mashcod.attendance.persistence.entity.FaceProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface FaceProfileRepository extends JpaRepository<FaceProfile, UUID> {

    Optional<FaceProfile> findByEmployeeId(UUID employeeId);

    Optional<FaceProfile> findByEmployeeIdAndStatus(UUID employeeId, String status);
}
