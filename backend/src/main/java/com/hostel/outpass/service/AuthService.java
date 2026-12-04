package com.hostel.outpass.service;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.entity.ParentStudentLink;
import com.hostel.outpass.entity.Role;
import com.hostel.outpass.entity.StudentProfile;
import com.hostel.outpass.entity.User;
import com.hostel.outpass.exception.ApiException;
import com.hostel.outpass.repository.ParentStudentLinkRepository;
import com.hostel.outpass.repository.StudentProfileRepository;
import com.hostel.outpass.repository.UserRepository;
import com.hostel.outpass.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepo;
    private final StudentProfileRepository profileRepo;
    private final ParentStudentLinkRepository linkRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public Dtos.LoginResponse login(Dtos.LoginRequest req) {
        String input = req.email().trim();
        Optional<User> userOpt = Optional.empty();

        if (input.contains("@")) {
            userOpt = userRepo.findByEmail(input.toLowerCase());
        } else {
            // Check if input is a student register number
            userOpt = profileRepo.findByRegisterNumber(input.toUpperCase())
                    .map(StudentProfile::getUser);
            if (userOpt.isEmpty()) {
                userOpt = userRepo.findByEmail(input.toLowerCase());
            }
        }

        User user = userOpt
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email/register number or password"));

        return new Dtos.LoginResponse(jwtService.generate(user), user.getId(), user.getName(), user.getRole());
    }

    @Transactional
    public Dtos.LoginResponse registerStudent(Dtos.StudentRegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        String regNo = req.registerNumber().trim().toUpperCase();

        if (userRepo.findByEmail(email).isPresent()) {
            throw ApiException.conflict("An account with email " + email + " already exists");
        }
        if (profileRepo.findByRegisterNumber(regNo).isPresent()) {
            throw ApiException.conflict("Register number " + regNo + " is already registered");
        }

        User user = new User();
        user.setName(req.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(Role.STUDENT);
        user = userRepo.save(user);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setRegisterNumber(regNo);
        profile.setHostel(req.hostel().trim());
        profile.setRoom(req.room().trim());
        profile.setBlacklisted(false);
        profileRepo.save(profile);

        return new Dtos.LoginResponse(jwtService.generate(user), user.getId(), user.getName(), user.getRole());
    }

    @Transactional
    public Dtos.LoginResponse registerParent(Dtos.ParentRegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        String studentRegNo = req.studentRegisterNumber().trim().toUpperCase();

        if (userRepo.findByEmail(email).isPresent()) {
            throw ApiException.conflict("An account with email " + email + " already exists");
        }

        StudentProfile studentProfile = profileRepo.findByRegisterNumber(studentRegNo)
                .orElseThrow(() -> ApiException.badRequest("Student with register number " + studentRegNo + " was not found. Please verify the register number with your child."));

        User parent = new User();
        parent.setName(req.name().trim());
        parent.setEmail(email);
        parent.setPasswordHash(passwordEncoder.encode(req.password()));
        parent.setRole(Role.PARENT);
        parent = userRepo.save(parent);

        ParentStudentLink link = new ParentStudentLink();
        link.setParent(parent);
        link.setStudent(studentProfile.getUser());
        linkRepo.save(link);

        return new Dtos.LoginResponse(jwtService.generate(parent), parent.getId(), parent.getName(), parent.getRole());
    }
}
