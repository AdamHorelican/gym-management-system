package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.service.UserService;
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

@RestController
@RequestMapping("/api/v1/membership")
@RequiresRole("MEMBER")
public class MembershipController {
  private final UserService userService;

  @Autowired
  public MembershipController(UserService userService) {
    this.userService = userService;
  }

  @GetMapping("/me")
  public ResponseEntity<?> getMyMembership(HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> userService.getMembership(me.userId()));
  }

  // "Pay and extend": a demo payment, adds 1 month
  @PostMapping("/me/extend")
  public ResponseEntity<?> extendMyMembership(HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> userService.extendMembership(me.userId()));
  }
}
