package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.service.NotificationService;
import dk.via.sep3.apigateway.security.AuthInterceptor;
import dk.via.sep3.apigateway.security.CurrentUser;
import dk.via.sep3.apigateway.security.RequiresRole;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static dk.via.sep3.apigateway.exception.GrpcErrorMapper.created;
import static dk.via.sep3.apigateway.exception.GrpcErrorMapper.noContent;
import static dk.via.sep3.apigateway.exception.GrpcErrorMapper.ok;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiresRole("MEMBER")
public class NotificationController {
  private final NotificationService notificationService;

  @Autowired
  public NotificationController(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  // the list and unreadCount for the bell in the menu
  @GetMapping("/me")
  public ResponseEntity<?> getMyNotifications(HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> notificationService.getNotifications(me.userId()));
  }

  @PutMapping("/me/read-all")
  public ResponseEntity<?> markAllAsRead(HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> Map.of("marked", notificationService.markAllAsRead(me.userId())));
  }
}
