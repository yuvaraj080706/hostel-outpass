package com.hostel.outpass.service;

import com.hostel.outpass.entity.Role;
import com.hostel.outpass.entity.StoredFile;
import com.hostel.outpass.exception.ApiException;
import com.hostel.outpass.repository.OutpassRepository;
import com.hostel.outpass.repository.ParentStudentLinkRepository;
import com.hostel.outpass.repository.StoredFileRepository;
import com.hostel.outpass.repository.StudentProfileRepository;
import com.hostel.outpass.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/** Photos and supporting documents are stored as bytea in PostgreSQL. */
@Service
@RequiredArgsConstructor
public class FileService {

    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "application/pdf");

    private final StoredFileRepository fileRepo;
    private final StudentProfileRepository profileRepo;
    private final OutpassRepository passRepo;
    private final ParentStudentLinkRepository linkRepo;

    @Transactional
    public StoredFile store(MultipartFile file, Long uploaderId, boolean imageOnly) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Choose a file to upload");
        }
        if (file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("File is larger than 2 MB");
        }
        String type = file.getContentType();
        if (type == null || !ALLOWED_TYPES.contains(type) || (imageOnly && type.equals("application/pdf"))) {
            throw ApiException.badRequest(imageOnly ? "Photo must be a JPEG or PNG image"
                    : "File must be a JPEG, PNG or PDF");
        }
        try {
            StoredFile stored = new StoredFile();
            stored.setFileName(file.getOriginalFilename() == null ? "file" : file.getOriginalFilename());
            stored.setContentType(type);
            stored.setSizeBytes(file.getSize());
            stored.setData(file.getBytes());
            stored.setUploadedBy(uploaderId);
            return fileRepo.save(stored);
        } catch (IOException e) {
            throw ApiException.badRequest("Could not read the uploaded file");
        }
    }

    /** Returns the file only if the caller is allowed to see it. */
    @Transactional(readOnly = true)
    public StoredFile getForUser(UUID id, AuthUser actor) {
        StoredFile file = fileRepo.findById(id).orElseThrow(() -> ApiException.notFound("File not found"));

        if (actor.role() == Role.WARDEN || actor.role() == Role.GUARD || actor.role() == Role.ADMIN) {
            return file;
        }
        Long ownerStudentId = ownerStudentId(id);

        if (actor.role() == Role.STUDENT) {
            boolean mine = actor.id().equals(file.getUploadedBy()) || actor.id().equals(ownerStudentId);
            if (mine) {
                return file;
            }
        }
        if (actor.role() == Role.PARENT && ownerStudentId != null
                && linkRepo.existsByParentIdAndStudentId(actor.id(), ownerStudentId)) {
            return file;
        }
        throw ApiException.forbidden("You cannot view this file");
    }

    private Long ownerStudentId(UUID fileId) {
        return profileRepo.findByPhotoFileId(fileId).map(p -> p.getUser().getId())
                .or(() -> passRepo.findFirstBySupportingDocFileId(fileId).map(o -> o.getStudent().getId()))
                .orElse(null);
    }
}
