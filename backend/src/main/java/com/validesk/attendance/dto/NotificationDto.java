package com.validesk.attendance.dto;

import com.validesk.attendance.model.Notification;
import java.time.Instant;

public record NotificationDto(Long id, String type, String message, String link, Instant createdAt, Instant readAt) {
    public static NotificationDto from(Notification notification) {
        return new NotificationDto(
                notification.getId(),
                notification.getType(),
                notification.getMessage(),
                notification.getLink(),
                notification.getCreatedAt(),
                notification.getReadAt()
        );
    }
}
