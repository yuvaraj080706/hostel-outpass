package com.hostel.outpass.service;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.entity.StoredFile;
import com.hostel.outpass.entity.StudentProfile;
import com.hostel.outpass.exception.ApiException;
import com.hostel.outpass.repository.ParentStudentLinkRepository;
import com.hostel.outpass.repository.StudentProfileRepository;
import com.hostel.outpass.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentProfileRepository profileRepo;
    private final ParentStudentLinkRepository linkRepo;
    private final FileService fileService;

    @Transactional(readOnly = true)
    public List<Dtos.StudentDto> list() {
        return profileRepo.findAll().stream()
                .sorted(Comparator.comparing(StudentProfile::getRegisterNumber))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Dtos.StudentDto getMyProfile(Long userId) {
        return toDto(find(userId));
    }

    @Transactional(readOnly = true)
    public List<Dtos.ParentDto> getMyParents(Long studentUserId) {
        return linkRepo.findByStudentId(studentUserId).stream()
                .map(link -> new Dtos.ParentDto(link.getParent().getId(), link.getParent().getName(), link.getParent().getEmail()))
                .toList();
    }

    @Transactional
    public Dtos.StudentDto setBlacklist(Long userId, Dtos.BlacklistRequest req) {
        StudentProfile profile = find(userId);
        if (req.blacklisted() && (req.reason() == null || req.reason().isBlank())) {
            throw ApiException.badRequest("A reason is required to blacklist a student");
        }
        profile.setBlacklisted(req.blacklisted());
        profile.setBlacklistReason(req.blacklisted() ? req.reason().trim() : null);
        return toDto(profile);
    }

    @Transactional
    public Dtos.StudentDto uploadPhoto(Long userId, MultipartFile file, AuthUser actor) {
        StudentProfile profile = find(userId);
        StoredFile stored = fileService.store(file, actor.id(), true);
        profile.setPhotoFileId(stored.getId());
        return toDto(profile);
    }

    private StudentProfile find(Long userId) {
        return profileRepo.findByUserId(userId).orElseThrow(() -> ApiException.notFound("Student not found"));
    }

    private Dtos.StudentDto toDto(StudentProfile p) {
        return new Dtos.StudentDto(p.getUser().getId(), p.getUser().getName(), p.getRegisterNumber(),
                p.getHostel(), p.getRoom(), p.isBlacklisted(), p.getBlacklistReason(), p.getPhotoFileId());
    }
}
