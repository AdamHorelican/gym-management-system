package dk.via.sep3.apigateway.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Arrays;

// runs before every request except login: checks the token and the role
@Component
public class AuthInterceptor implements HandlerInterceptor {
  private static final String CURRENT_USER = "currentUser";

  private final JwtService jwtService;

  @Autowired
  public AuthInterceptor(JwtService jwtService) {
    this.jwtService = jwtService;
  }

  // the logged-in user of this request; controllers use it instead of an id from the request body
  public static CurrentUser currentUser(HttpServletRequest request) {
    return (CurrentUser) request.getAttribute(CURRENT_USER);
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws IOException {
    // the browser's CORS check (OPTIONS) is sent without a token
    if ("OPTIONS".equals(request.getMethod()) || !(handler instanceof HandlerMethod method)) {
      return true;
    }

    String header = request.getHeader("Authorization");
    if (header == null || !header.startsWith("Bearer ")) {
      return reject(response, HttpStatus.UNAUTHORIZED, "Please log in.");
    }
    CurrentUser user;
    try {
      user = jwtService.readToken(header.substring("Bearer ".length()));
    } catch (JwtException | IllegalArgumentException e) {
      return reject(response, HttpStatus.UNAUTHORIZED, "Your login is not valid or has expired. Please log in again.");
    }

    RequiresRole requiresRole = method.getMethodAnnotation(RequiresRole.class);
    if (requiresRole == null) {
      requiresRole = method.getBeanType().getAnnotation(RequiresRole.class);
    }
    if (requiresRole != null && !Arrays.asList(requiresRole.value()).contains(user.role())) {
      return reject(response, HttpStatus.FORBIDDEN, "You are not allowed to do this.");
    }

    request.setAttribute(CURRENT_USER, user);
    return true;
  }

  private boolean reject(HttpServletResponse response, HttpStatus status, String message) throws IOException {
    response.setStatus(status.value());
    response.setContentType("application/json");
    response.setCharacterEncoding("UTF-8");
    response.getWriter().write("{\"message\":\"" + message + "\"}");
    return false;
  }
}
