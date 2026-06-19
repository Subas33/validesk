package com.validesk.attendance.controller;

import com.validesk.attendance.dto.NotificationDto;
import com.validesk.attendance.model.Notification;
import com.validesk.attendance.repository.NotificationRepository;
import com.validesk.attendance.service.ApiException;
import com.validesk.attendance.service.CurrentUserService;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notifications")
public class NotificationController {
    private final NotificationRepository notifications;
    private final CurrentUserService currentUser;

    public NotificationController(NotificationRepository notifications, CurrentUserService currentUser) {
        this.notifications = notifications;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<NotificationDto> list() {
        return notifications.findByUserIdOrderByCreatedAtDesc(currentUser.get().getId()).stream().map(NotificationDto::from).toList();
    }

    @PatchMapping("/{id}/read")
    public NotificationDto read(@PathVariable Long id) {
        Notification notification = notifications.findById(id).orElseThrow(() -> ApiException.notFound("Notification not found"));
        if (!notification.getUser().getId().equals(currentUser.get().getId())) {
            throw ApiException.forbidden("Notification is not yours");
        }
        notification.setReadAt(Instant.now());
        return NotificationDto.from(notifications.save(notification));
    }
}
