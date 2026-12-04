package com.hostel.outpass.dto;

import com.hostel.outpass.entity.ApprovalStatus;
import com.hostel.outpass.entity.PassStatus;
import com.hostel.outpass.entity.PassType;
import com.hostel.outpass.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

/** All request and response shapes in one place to keep the core project small. */
public final class Dtos {

    private Dtos() {
    }

    // ----- auth -----
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record LoginResponse(String token, Long userId, String name, Role role) {
    }

    public record StudentRegisterRequest(
            @NotBlank String name,
            @NotBlank @jakarta.validation.constraints.Email String email,
            @NotBlank @jakarta.validation.constraints.Size(min = 6, message = "Password must be at least 6 characters") String password,
            @NotBlank String registerNumber,
            @NotBlank String hostel,
            @NotBlank String room) {
    }

    public record ParentRegisterRequest(
            @NotBlank String name,
            @NotBlank @jakarta.validation.constraints.Email String email,
            @NotBlank @jakarta.validation.constraints.Size(min = 6, message = "Password must be at least 6 characters") String password,
            @NotBlank String studentRegisterNumber) {
    }

    public record LinkStudentRequest(
            @NotBlank String registerNumber) {
    }

    public record ParentDto(
            Long userId,
            String name,
            String email) {
    }

    // ----- passes -----
    public record CreatePassRequest(
            @NotNull PassType type,
            @NotBlank String reason,
            @NotNull Instant plannedDeparture,
            @NotNull Instant plannedReturn,
            UUID supportingDocFileId) {
    }

    public record OverrideRequest(@NotBlank String reason) {
    }

    public record PassDto(
            Long id,
            Long studentId,
            String studentName,
            String registerNumber,
            String hostel,
            String room,
            PassType type,
            String reason,
            Instant plannedDeparture,
            Instant plannedReturn,
            PassStatus status,
            ApprovalStatus parentStatus,
            ApprovalStatus wardenStatus,
            boolean override,
            String overrideReason,
            UUID supportingDocFileId,
            Instant exitAt,
            Instant returnAt,
            Instant createdAt) {
    }

    // ----- gate -----
    public record GateLookupRequest(@NotBlank String registerNumber) {
    }

    public record GateConfirmRequest(@NotNull Long passId) {
    }

    public record GateLookupResponse(
            String studentName,
            String registerNumber,
            String hostel,
            String room,
            UUID photoFileId,
            boolean blacklisted,
            String blacklistReason,
            Long passId,
            PassType passType,
            String reason,
            Instant plannedDeparture,
            Instant plannedReturn,
            PassStatus status,
            String action) {
    }

    public record GateConfirmResponse(String action, PassStatus status, Instant at, String message) {
    }

    // ----- notifications -----
    public record NotificationDto(Long id, String message, Long passId, boolean seen, Instant createdAt) {
    }

    // ----- files -----
    public record FileResponse(UUID id, String fileName) {
    }

    // ----- students -----
    public record StudentDto(
            Long userId,
            String name,
            String registerNumber,
            String hostel,
            String room,
            boolean blacklisted,
            String blacklistReason,
            UUID photoFileId) {
    }

    public record BlacklistRequest(boolean blacklisted, String reason) {
    }
}
