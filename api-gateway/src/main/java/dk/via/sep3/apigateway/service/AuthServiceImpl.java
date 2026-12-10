package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.config.GrpcClientConfig;
import dk.via.sep3.apigateway.dto.LoginResponseDTO;
import dk.via.sep3.apigateway.security.CurrentUser;
import dk.via.sep3.apigateway.security.JwtService;
import dk.via.sep3.generated.LoginRequest;
import dk.via.sep3.generated.User;
import dk.via.sep3.generated.UserServiceGrpc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class AuthServiceImpl implements AuthService {
  private final UserServiceGrpc.UserServiceBlockingStub userStub;
  private final JwtService jwtService;

  @Autowired
  public AuthServiceImpl(UserServiceGrpc.UserServiceBlockingStub userStub, JwtService jwtService) {
    this.userStub = userStub;
    this.jwtService = jwtService;
  }

  // throws StatusRuntimeException: UNAUTHENTICATED for a wrong password or deactivated account
  @Override
  public LoginResponseDTO login(String email, String password) {
    User user = userStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS)
        .login(LoginRequest.newBuilder().setEmail(email).setPassword(password).build())
        .getUser();
    CurrentUser currentUser = new CurrentUser(user.getId(), user.getRole(), user.getName());
    String token = jwtService.createToken(currentUser);
    return new LoginResponseDTO(token, jwtService.expiresAt(token), user.getId(), user.getName(), user.getRole());
  }
}
