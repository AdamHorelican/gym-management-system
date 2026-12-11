package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.config.GrpcClientConfig;
import dk.via.sep3.apigateway.dto.NotificationDTO;
import dk.via.sep3.apigateway.dto.NotificationListDTO;
import dk.via.sep3.generated.GetNotificationsRequest;
import dk.via.sep3.generated.MarkAllAsReadRequest;
import dk.via.sep3.generated.Notification;
import dk.via.sep3.generated.NotificationListResponse;
import dk.via.sep3.generated.NotificationServiceGrpc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class NotificationServiceImpl implements NotificationService {
  private final NotificationServiceGrpc.NotificationServiceBlockingStub notificationStub;

  @Autowired
  public NotificationServiceImpl(NotificationServiceGrpc.NotificationServiceBlockingStub notificationStub) {
    this.notificationStub = notificationStub;
  }

  @Override
  public NotificationListDTO getNotifications(int memberId) {
    NotificationListResponse response = stub().getNotifications(GetNotificationsRequest.newBuilder()
        .setMemberId(memberId).build());
    List<NotificationDTO> notifications = new ArrayList<>();
    for (Notification n : response.getNotificationsList()) {
      notifications.add(new NotificationDTO(n.getId(), n.getType(), n.getTitle(), n.getMessage(),
          n.getCreatedAt(), n.getRead()));
    }
    return new NotificationListDTO(notifications, response.getUnreadCount());
  }

  @Override
  public int markAllAsRead(int memberId) {
    return stub().markAllAsRead(MarkAllAsReadRequest.newBuilder().setMemberId(memberId).build()).getMarked();
  }

  private NotificationServiceGrpc.NotificationServiceBlockingStub stub() {
    return notificationStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS);
  }
}
