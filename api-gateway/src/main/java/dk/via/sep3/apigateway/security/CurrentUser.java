package dk.via.sep3.apigateway.security;

// the logged-in user, read from the login token
public record CurrentUser(Integer userId, String role, String name) {
}
