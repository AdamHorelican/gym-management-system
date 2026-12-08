package dk.via.sep3.workoutservice.dto;

import java.time.LocalDateTime;

public record NotificationEvent(String type, Integer memberId, String memberName, String memberEmail, String title,
    String message, LocalDateTime createdAt) {
}
