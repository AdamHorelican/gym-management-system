package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.dto.LoginRequestDTO;
import dk.via.sep3.apigateway.exception.GrpcErrorMapper;
import dk.via.sep3.apigateway.security.AuthInterceptor;
import dk.via.sep3.apigateway.security.CurrentUser;
import dk.via.sep3.apigateway.service.AuthService;
import io.grpc.StatusRuntimeException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
  private final AuthService authService;

  @Autowired
  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  // the only endpoint without a token; logout has no endpoint, Blazor just forgets the token
  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody LoginRequestDTO login) {
    if (login == null || isBlank(login.email()) || isBlank(login.password())) {
      return ResponseEntity.badRequest().body(Map.of("message", "Enter your email and password."));
    }
    try {
      return ResponseEntity.ok(authService.login(login.email(), login.password()));
    } catch (StatusRuntimeException e) {
      return GrpcErrorMapper.toResponse(e);
    }
  }

  // who is logged in; Blazor can use it to check that a saved token is still valid
  @GetMapping("/me")
  public CurrentUser me(HttpServletRequest request) {
    return AuthInterceptor.currentUser(request);
  }

  private boolean isBlank(String text) {
    return text == null || text.isBlank();
  }
}
