package com.hostel.outpass.controller;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.entity.PassStatus;
import com.hostel.outpass.security.AuthUser;
import com.hostel.outpass.service.PassService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/passes")
@RequiredArgsConstructor
public class PassController {

    private final PassService passService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public Dtos.PassDto create(@AuthenticationPrincipal AuthUser actor, @Valid @RequestBody Dtos.CreatePassRequest req) {
        return passService.create(actor, req);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public List<Dtos.PassDto> mine(@AuthenticationPrincipal AuthUser actor) {
        return passService.mine(actor);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('WARDEN','PARENT')")
    public List<Dtos.PassDto> pending(@AuthenticationPrincipal AuthUser actor) {
        return passService.pending(actor);
    }

    @GetMapping("/parent-history")
    @PreAuthorize("hasRole('PARENT')")
    public List<Dtos.PassDto> parentHistory(@AuthenticationPrincipal AuthUser actor) {
        return passService.forParent(actor);
    }

    /** Warden view of the latest 100 passes, optionally filtered by status (for example OVERDUE). */
    @GetMapping
    @PreAuthorize("hasRole('WARDEN')")
    public List<Dtos.PassDto> all(@RequestParam(required = false) PassStatus status) {
        return passService.all(status);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('WARDEN','PARENT')")
    public Dtos.PassDto approve(@PathVariable Long id, @AuthenticationPrincipal AuthUser actor) {
        return passService.approve(id, actor);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('WARDEN','PARENT')")
    public Dtos.PassDto reject(@PathVariable Long id, @AuthenticationPrincipal AuthUser actor) {
        return passService.reject(id, actor);
    }

    @PostMapping("/{id}/override")
    @PreAuthorize("hasRole('WARDEN')")
    public Dtos.PassDto override(@PathVariable Long id,
                                 @AuthenticationPrincipal AuthUser actor,
                                 @Valid @RequestBody Dtos.OverrideRequest req) {
        return passService.override(id, actor, req.reason());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('STUDENT')")
    public Dtos.PassDto cancel(@PathVariable Long id, @AuthenticationPrincipal AuthUser actor) {
        return passService.cancel(id, actor);
    }
}
