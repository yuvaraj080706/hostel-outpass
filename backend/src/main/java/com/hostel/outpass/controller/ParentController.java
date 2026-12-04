package com.hostel.outpass.controller;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.security.AuthUser;
import com.hostel.outpass.service.ParentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/parents")
@RequiredArgsConstructor
public class ParentController {

    private final ParentService parentService;

    @GetMapping("/students")
    @PreAuthorize("hasRole('PARENT')")
    public List<Dtos.StudentDto> getMyStudents(@AuthenticationPrincipal AuthUser actor) {
        return parentService.getMyStudents(actor.id());
    }

    @PostMapping("/link")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PARENT')")
    public Dtos.StudentDto linkStudent(@AuthenticationPrincipal AuthUser actor,
                                      @Valid @RequestBody Dtos.LinkStudentRequest req) {
        return parentService.linkStudent(actor.id(), req);
    }

    @DeleteMapping("/students/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PARENT')")
    public void unlinkStudent(@AuthenticationPrincipal AuthUser actor, @PathVariable Long studentId) {
        parentService.unlinkStudent(actor.id(), studentId);
    }
}
