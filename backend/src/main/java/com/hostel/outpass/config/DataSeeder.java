package com.hostel.outpass.config;

import com.hostel.outpass.entity.*;
import com.hostel.outpass.repository.ParentStudentLinkRepository;
import com.hostel.outpass.repository.StudentProfileRepository;
import com.hostel.outpass.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates sample accounts on first start so the app can be tried straight away.
 * Every account uses the password "password123". Remove this class before real use.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private static final String PASSWORD = "password123";

    private final UserRepository userRepo;
    private final StudentProfileRepository profileRepo;
    private final ParentStudentLinkRepository linkRepo;
    private final PasswordEncoder encoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepo.count() > 0) {
            return;
        }
        createUser("Asha Admin", "admin@hostel.com", Role.ADMIN);
        createUser("Wilson Warden", "warden@hostel.com", Role.WARDEN);
        createUser("Gopal Guard", "guard@hostel.com", Role.GUARD);

        User riya = createStudent("Riya Sharma", "riya@hostel.com", "REG1001", "Block A", "A-204");
        User karan = createStudent("Karan Mehta", "karan@hostel.com", "REG1002", "Block B", "B-110");

        User riyaParent = createUser("Meera Sharma", "meera.parent@hostel.com", Role.PARENT);
        User karanParent = createUser("Vijay Mehta", "vijay.parent@hostel.com", Role.PARENT);
        link(riyaParent, riya);
        link(karanParent, karan);

        log.info("Seeded sample accounts. Password for all of them: {}", PASSWORD);
    }

    private User createUser(String name, String email, Role role) {
        User u = new User();
        u.setName(name);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(PASSWORD));
        u.setRole(role);
        return userRepo.save(u);
    }

    private User createStudent(String name, String email, String registerNumber, String hostel, String room) {
        User user = createUser(name, email, Role.STUDENT);
        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setRegisterNumber(registerNumber);
        profile.setHostel(hostel);
        profile.setRoom(room);
        profileRepo.save(profile);
        return user;
    }

    private void link(User parent, User student) {
        ParentStudentLink l = new ParentStudentLink();
        l.setParent(parent);
        l.setStudent(student);
        linkRepo.save(l);
    }
}
