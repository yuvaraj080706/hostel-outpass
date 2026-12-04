package com.hostel.outpass.service;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.entity.Notification;
import com.hostel.outpass.entity.Role;
import com.hostel.outpass.entity.User;
import com.hostel.outpass.exception.ApiException;
import com.hostel.outpass.repository.NotificationRepository;
import com.hostel.outpass.repository.ParentStudentLinkRepository;
import com.hostel.outpass.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepo;
    private final UserRepository userRepo;
    private final ParentStudentLinkRepository linkRepo;

    public void send(User user, String message, Long passId) {
        Notification n = new Notification();
        n.setUser(user);
        n.setMessage(message);
        n.setPassId(passId);
        notificationRepo.save(n);
    }

    public void notifyWardens(String message, Long passId) {
        userRepo.findByRole(Role.WARDEN).forEach(w -> send(w, message, passId));
    }

    public void notifyParentsOf(Long studentId, String message, Long passId) {
        linkRepo.findByStudentId(studentId).forEach(link -> send(link.getParent(), message, passId));
    }

    @Transactional(readOnly = true)
    public List<Dtos.NotificationDto> listFor(Long userId) {
        return notificationRepo.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(n -> new Dtos.NotificationDto(n.getId(), n.getMessage(), n.getPassId(), n.isSeen(), n.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void markRead(Long notificationId, Long userId) {
        Notification n = notificationRepo.findById(notificationId)
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        if (!n.getUser().getId().equals(userId)) {
            throw ApiException.forbidden("Not your notification");
        }
        n.setSeen(true);
    }
}
