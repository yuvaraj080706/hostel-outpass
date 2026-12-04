package com.hostel.outpass.controller;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.entity.StoredFile;
import com.hostel.outpass.security.AuthUser;
import com.hostel.outpass.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    /** Upload a supporting document (JPEG, PNG or PDF, up to 2 MB). Returns the id to attach to a pass. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('STUDENT','WARDEN','ADMIN')")
    public Dtos.FileResponse upload(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal AuthUser actor) {
        StoredFile stored = fileService.store(file, actor.id(), false);
        return new Dtos.FileResponse(stored.getId(), stored.getFileName());
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> download(@PathVariable UUID id, @AuthenticationPrincipal AuthUser actor) {
        StoredFile file = fileService.getForUser(id, actor);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(file.getFileName(), StandardCharsets.UTF_8).build().toString())
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(file.getData());
    }
}
