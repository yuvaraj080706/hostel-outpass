package com.hostel.outpass.controller;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Dtos.LoginResponse login(@Valid @RequestBody Dtos.LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/register/student")
    @ResponseStatus(HttpStatus.CREATED)
    public Dtos.LoginResponse registerStudent(@Valid @RequestBody Dtos.StudentRegisterRequest req) {
        return authService.registerStudent(req);
    }

    @PostMapping("/register/parent")
    @ResponseStatus(HttpStatus.CREATED)
    public Dtos.LoginResponse registerParent(@Valid @RequestBody Dtos.ParentRegisterRequest req) {
        return authService.registerParent(req);
    }
}
