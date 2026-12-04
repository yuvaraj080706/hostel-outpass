package com.hostel.outpass.service;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.entity.ParentStudentLink;
import com.hostel.outpass.entity.StudentProfile;
import com.hostel.outpass.entity.User;
import com.hostel.outpass.exception.ApiException;
import com.hostel.outpass.repository.ParentStudentLinkRepository;
import com.hostel.outpass.repository.StudentProfileRepository;
import com.hostel.outpass.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ParentService {

    private final ParentStudentLinkRepository linkRepo;
    private final StudentProfileRepository profileRepo;
    private final UserRepository userRepo;

    @Transactional(readOnly = true)
    public List<Dtos.StudentDto> getMyStudents(Long parentUserId) {
        List<ParentStudentLink> links = linkRepo.findByParentId(parentUserId);
        List<Long> studentUserIds = links.stream().map(l -> l.getStudent().getId()).toList();
        if (studentUserIds.isEmpty()) {
            return List.of();
        }
        return profileRepo.findByUserIdIn(studentUserIds).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public Dtos.StudentDto linkStudent(Long parentUserId, Dtos.LinkStudentRequest req) {
        String regNo = req.registerNumber().trim().toUpperCase();
        StudentProfile profile = profileRepo.findByRegisterNumber(regNo)
                .orElseThrow(() -> ApiException.badRequest("Student with register number " + regNo + " was not found"));

        Long studentUserId = profile.getUser().getId();
        if (linkRepo.existsByParentIdAndStudentId(parentUserId, studentUserId)) {
            throw ApiException.conflict("This student is already linked to your account");
        }

        User parent = userRepo.findById(parentUserId)
                .orElseThrow(() -> ApiException.notFound("Parent account not found"));

        ParentStudentLink link = new ParentStudentLink();
        link.setParent(parent);
        link.setStudent(profile.getUser());
        linkRepo.save(link);

        return toDto(profile);
    }

    @Transactional
    public void unlinkStudent(Long parentUserId, Long studentId) {
        linkRepo.findByParentIdAndStudentId(parentUserId, studentId)
                .ifPresent(linkRepo::delete);
    }

    private Dtos.StudentDto toDto(StudentProfile p) {
        return new Dtos.StudentDto(p.getUser().getId(), p.getUser().getName(), p.getRegisterNumber(),
                p.getHostel(), p.getRoom(), p.isBlacklisted(), p.getBlacklistReason(), p.getPhotoFileId());
    }
}
