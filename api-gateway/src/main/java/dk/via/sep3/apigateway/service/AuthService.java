package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.dto.LoginResponseDTO;

public interface AuthService {
  // checks email and password in the Booking Service and creates a login token
  LoginResponseDTO login(String email, String password);
}
