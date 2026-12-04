package com.hostel.outpass.repository;

import com.hostel.outpass.entity.ParentStudentLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParentStudentLinkRepository extends JpaRepository<ParentStudentLink, Long> {
    List<ParentStudentLink> findByStudentId(Long studentId);

    List<ParentStudentLink> findByParentId(Long parentId);

    boolean existsByParentIdAndStudentId(Long parentId, Long studentId);

    Optional<ParentStudentLink> findByParentIdAndStudentId(Long parentId, Long studentId);
}
