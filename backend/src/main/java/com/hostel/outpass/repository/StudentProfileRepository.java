package com.hostel.outpass.repository;

import com.hostel.outpass.entity.StudentProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByUserId(Long userId);

    Optional<StudentProfile> findByRegisterNumber(String registerNumber);

    List<StudentProfile> findByUserIdIn(Collection<Long> userIds);

    Optional<StudentProfile> findByPhotoFileId(UUID photoFileId);
}
