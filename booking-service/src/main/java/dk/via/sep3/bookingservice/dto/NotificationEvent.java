package dk.via.sep3.bookingservice.dto;

import java.time.LocalDateTime;

// the JSON message sent through RabbitMQ to the Notification Service
public record NotificationEvent(String type, Integer memberId, String memberName, String memberEmail, String title,
    String message, LocalDateTime createdAt) {
}
