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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParentServiceTest {

    @Mock
    private ParentStudentLinkRepository linkRepo;
    @Mock
    private StudentProfileRepository profileRepo;
    @Mock
    private UserRepository userRepo;

    private ParentService parentService;

    @BeforeEach
    void setUp() {
        parentService = new ParentService(linkRepo, profileRepo, userRepo);
    }

    @Test
    void testGetMyStudents() {
        User parent = new User();
        parent.setId(1L);

        User student = new User();
        student.setId(2L);
        student.setName("Riya");

        ParentStudentLink link = new ParentStudentLink();
        link.setId(10L);
        link.setParent(parent);
        link.setStudent(student);

        StudentProfile profile = new StudentProfile();
        profile.setUser(student);
        profile.setRegisterNumber("REG1001");
        profile.setHostel("Block A");
        profile.setRoom("A-204");

        when(linkRepo.findByParentId(1L)).thenReturn(List.of(link));
        when(profileRepo.findByUserIdIn(List.of(2L))).thenReturn(List.of(profile));

        List<Dtos.StudentDto> students = parentService.getMyStudents(1L);

        assertEquals(1, students.size());
        assertEquals("Riya", students.get(0).name());
        assertEquals("REG1001", students.get(0).registerNumber());
    }

    @Test
    void testLinkStudentSuccess() {
        Dtos.LinkStudentRequest req = new Dtos.LinkStudentRequest("REG1002");

        User parent = new User();
        parent.setId(1L);

        User student = new User();
        student.setId(3L);
        student.setName("Karan");

        StudentProfile profile = new StudentProfile();
        profile.setUser(student);
        profile.setRegisterNumber("REG1002");
        profile.setHostel("Block B");
        profile.setRoom("B-110");

        when(profileRepo.findByRegisterNumber("REG1002")).thenReturn(Optional.of(profile));
        when(linkRepo.existsByParentIdAndStudentId(1L, 3L)).thenReturn(false);
        when(userRepo.findById(1L)).thenReturn(Optional.of(parent));

        Dtos.StudentDto result = parentService.linkStudent(1L, req);

        assertNotNull(result);
        assertEquals("Karan", result.name());
        assertEquals("REG1002", result.registerNumber());

        ArgumentCaptor<ParentStudentLink> captor = ArgumentCaptor.forClass(ParentStudentLink.class);
        verify(linkRepo).save(captor.capture());
        assertEquals(parent, captor.getValue().getParent());
        assertEquals(student, captor.getValue().getStudent());
    }

    @Test
    void testLinkStudentAlreadyLinkedThrowsConflict() {
        Dtos.LinkStudentRequest req = new Dtos.LinkStudentRequest("REG1002");

        User student = new User();
        student.setId(3L);

        StudentProfile profile = new StudentProfile();
        profile.setUser(student);
        profile.setRegisterNumber("REG1002");

        when(profileRepo.findByRegisterNumber("REG1002")).thenReturn(Optional.of(profile));
        when(linkRepo.existsByParentIdAndStudentId(1L, 3L)).thenReturn(true);

        assertThrows(ApiException.class, () -> parentService.linkStudent(1L, req));
        verify(linkRepo, never()).save(any());
    }
}
