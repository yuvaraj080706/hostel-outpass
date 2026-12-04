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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepo;
    @Mock
    private StudentProfileRepository profileRepo;
    @Mock
    private ParentStudentLinkRepository linkRepo;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepo, profileRepo, linkRepo, passwordEncoder, jwtService);
    }

    @Test
    void testRegisterStudentSuccess() {
        Dtos.StudentRegisterRequest req = new Dtos.StudentRegisterRequest(
                "Ankit", "ankit@hostel.com", "secret123", "REG2001", "Block C", "C-301");

        when(userRepo.findByEmail("ankit@hostel.com")).thenReturn(Optional.empty());
        when(profileRepo.findByRegisterNumber("REG2001")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("hashed_secret");

        User savedUser = new User();
        savedUser.setId(10L);
        savedUser.setName("Ankit");
        savedUser.setEmail("ankit@hostel.com");
        savedUser.setRole(Role.STUDENT);
        when(userRepo.save(any(User.class))).thenReturn(savedUser);
        when(jwtService.generate(savedUser)).thenReturn("jwt-token-123");

        Dtos.LoginResponse response = authService.registerStudent(req);

        assertNotNull(response);
        assertEquals("jwt-token-123", response.token());
        assertEquals(10L, response.userId());
        assertEquals(Role.STUDENT, response.role());

        verify(profileRepo).save(any(StudentProfile.class));
    }

    @Test
    void testRegisterParentSuccessAndLinksStudent() {
        Dtos.ParentRegisterRequest req = new Dtos.ParentRegisterRequest(
                "Suresh", "suresh@parent.com", "secret123", "REG2001");

        when(userRepo.findByEmail("suresh@parent.com")).thenReturn(Optional.empty());

        User studentUser = new User();
        studentUser.setId(10L);
        studentUser.setName("Ankit");

        StudentProfile profile = new StudentProfile();
        profile.setUser(studentUser);
        profile.setRegisterNumber("REG2001");
        when(profileRepo.findByRegisterNumber("REG2001")).thenReturn(Optional.of(profile));
        when(passwordEncoder.encode("secret123")).thenReturn("hashed_secret");

        User savedParent = new User();
        savedParent.setId(20L);
        savedParent.setName("Suresh");
        savedParent.setRole(Role.PARENT);
        when(userRepo.save(any(User.class))).thenReturn(savedParent);
        when(jwtService.generate(savedParent)).thenReturn("parent-jwt-token");

        Dtos.LoginResponse response = authService.registerParent(req);

        assertNotNull(response);
        assertEquals("parent-jwt-token", response.token());
        assertEquals(Role.PARENT, response.role());

        ArgumentCaptor<ParentStudentLink> linkCaptor = ArgumentCaptor.forClass(ParentStudentLink.class);
        verify(linkRepo).save(linkCaptor.capture());
        ParentStudentLink savedLink = linkCaptor.getValue();
        assertEquals(savedParent, savedLink.getParent());
        assertEquals(studentUser, savedLink.getStudent());
    }

    @Test
    void testRegisterParentStudentNotFoundThrowsException() {
        Dtos.ParentRegisterRequest req = new Dtos.ParentRegisterRequest(
                "Suresh", "suresh@parent.com", "secret123", "NONEXISTENT");

        when(userRepo.findByEmail("suresh@parent.com")).thenReturn(Optional.empty());
        when(profileRepo.findByRegisterNumber("NONEXISTENT")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> authService.registerParent(req));
        verify(linkRepo, never()).save(any());
    }

    @Test
    void testLoginWithRegisterNumber() {
        Dtos.LoginRequest req = new Dtos.LoginRequest("REG1001", "password123");

        User studentUser = new User();
        studentUser.setId(5L);
        studentUser.setName("Riya");
        studentUser.setPasswordHash("hashed_pwd");
        studentUser.setRole(Role.STUDENT);

        StudentProfile profile = new StudentProfile();
        profile.setUser(studentUser);
        profile.setRegisterNumber("REG1001");

        when(profileRepo.findByRegisterNumber("REG1001")).thenReturn(Optional.of(profile));
        when(passwordEncoder.matches("password123", "hashed_pwd")).thenReturn(true);
        when(jwtService.generate(studentUser)).thenReturn("token-student");

        Dtos.LoginResponse response = authService.login(req);

        assertNotNull(response);
        assertEquals("token-student", response.token());
        assertEquals(5L, response.userId());
        assertEquals(Role.STUDENT, response.role());
    }
}
