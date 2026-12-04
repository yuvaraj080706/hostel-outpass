package com.hostel.outpass.service;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.entity.Outpass;
import com.hostel.outpass.entity.StudentProfile;
import com.hostel.outpass.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PassMapper {

    private final StudentProfileRepository profileRepo;

    public Dtos.PassDto toDto(Outpass pass) {
        return toDtos(List.of(pass)).get(0);
    }

    /** Loads all student profiles for the list in one query. */
    public List<Dtos.PassDto> toDtos(List<Outpass> passes) {
        Set<Long> studentIds = passes.stream().map(o -> o.getStudent().getId()).collect(Collectors.toSet());
        Map<Long, StudentProfile> profiles = studentIds.isEmpty()
                ? Map.of()
                : profileRepo.findByUserIdIn(studentIds).stream()
                .collect(Collectors.toMap(p -> p.getUser().getId(), p -> p));

        return passes.stream().map(o -> {
            StudentProfile sp = profiles.get(o.getStudent().getId());
            return new Dtos.PassDto(
                    o.getId(),
                    o.getStudent().getId(),
                    o.getStudent().getName(),
                    sp != null ? sp.getRegisterNumber() : null,
                    sp != null ? sp.getHostel() : null,
                    sp != null ? sp.getRoom() : null,
                    o.getType(),
                    o.getReason(),
                    o.getPlannedDeparture(),
                    o.getPlannedReturn(),
                    o.getStatus(),
                    o.getParentStatus(),
                    o.getWardenStatus(),
                    o.isOverride(),
                    o.getOverrideReason(),
                    o.getSupportingDocFileId(),
                    o.getExitAt(),
                    o.getReturnAt(),
                    o.getCreatedAt());
        }).toList();
    }
}
