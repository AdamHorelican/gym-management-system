package dk.via.sep3.apigateway.dto;

import java.util.List;

public record NotificationListDTO(List<NotificationDTO> notifications, int unreadCount) {
}
