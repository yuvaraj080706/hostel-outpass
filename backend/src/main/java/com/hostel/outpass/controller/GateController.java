package com.hostel.outpass.controller;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.security.AuthUser;
import com.hostel.outpass.service.GateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gate")
@RequiredArgsConstructor
@PreAuthorize("hasRole('GUARD')")
public class GateController {

    private final GateService gateService;

    @PostMapping("/lookup")
    public Dtos.GateLookupResponse lookup(@Valid @RequestBody Dtos.GateLookupRequest req) {
        return gateService.lookup(req.registerNumber());
    }

    @PostMapping("/confirm")
    public Dtos.GateConfirmResponse confirm(@AuthenticationPrincipal AuthUser guard,
                                            @Valid @RequestBody Dtos.GateConfirmRequest req) {
        return gateService.confirm(req.passId(), guard);
    }
}
