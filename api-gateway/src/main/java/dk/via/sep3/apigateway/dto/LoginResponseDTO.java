package dk.via.sep3.apigateway.dto;

import java.time.Instant;

// Blazor keeps the token and sends it as "Authorization: Bearer <token>" with every request
public record LoginResponseDTO(String token, Instant expiresAt, Integer userId, String name, String role) {
}
