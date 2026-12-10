package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.dto.NotificationListDTO;

public interface NotificationService {
  NotificationListDTO getNotifications(int memberId);

  int markAllAsRead(int memberId);
}
