package dk.via.sep3.apigateway.dto;

public record NotificationDTO(Integer id, String type, String title, String message, String createdAt,
    boolean read) {
}
