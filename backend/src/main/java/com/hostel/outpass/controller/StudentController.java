package com.hostel.outpass.controller;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.security.AuthUser;
import com.hostel.outpass.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public Dtos.StudentDto me(@AuthenticationPrincipal AuthUser actor) {
        return studentService.getMyProfile(actor.id());
    }

    @GetMapping("/me/parents")
    @PreAuthorize("hasRole('STUDENT')")
    public List<Dtos.ParentDto> myParents(@AuthenticationPrincipal AuthUser actor) {
        return studentService.getMyParents(actor.id());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('WARDEN','ADMIN')")
    public List<Dtos.StudentDto> list() {
        return studentService.list();
    }

    @PutMapping("/{userId}/blacklist")
    @PreAuthorize("hasAnyRole('WARDEN','ADMIN')")
    public Dtos.StudentDto blacklist(@PathVariable Long userId, @RequestBody Dtos.BlacklistRequest req) {
        return studentService.setBlacklist(userId, req);
    }

    @PostMapping(value = "/{userId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.StudentDto uploadPhoto(@PathVariable Long userId,
                                       @RequestParam("file") MultipartFile file,
                                       @AuthenticationPrincipal AuthUser actor) {
        return studentService.uploadPhoto(userId, file, actor);
    }
}
