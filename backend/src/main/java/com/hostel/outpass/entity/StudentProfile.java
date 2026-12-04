package com.hostel.outpass.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "student_profiles")
@Getter
@Setter
@NoArgsConstructor
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "register_number", nullable = false, unique = true)
    private String registerNumber;

    private String hostel;

    private String room;

    /** Points to stored_files.id (the photo bytes live in PostgreSQL). */
    @Column(name = "photo_file_id")
    private UUID photoFileId;

    @Column(nullable = false)
    private boolean blacklisted;

    @Column(name = "blacklist_reason")
    private String blacklistReason;
}
