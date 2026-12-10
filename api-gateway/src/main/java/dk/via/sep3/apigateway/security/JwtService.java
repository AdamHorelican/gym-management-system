package dk.via.sep3.apigateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {
  private final SecretKey key;
  private final Duration lifetime;

  public JwtService(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration-hours}") int hours) {
    if (secret == null || secret.length() < 32) {
      throw new IllegalStateException("JWT_SECRET in .env must be at least 32 characters.");
    }
    this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.lifetime = Duration.ofHours(hours);
  }

  // a signed token with the user's id, role and name; nobody can change it without the secret
  public String createToken(CurrentUser user) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(String.valueOf(user.userId()))
        .claim("role", user.role())
        .claim("name", user.name())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(lifetime)))
        .signWith(key)
        .compact();
  }

  public Instant expiresAt(String token) {
    return claims(token).getExpiration().toInstant();
  }

  // throws JwtException if the token was changed, signed with another secret or has expired
  public CurrentUser readToken(String token) throws JwtException {
    Claims claims = claims(token);
    return new CurrentUser(Integer.valueOf(claims.getSubject()), claims.get("role", String.class),
        claims.get("name", String.class));
  }

  private Claims claims(String token) {
    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
  }
}
