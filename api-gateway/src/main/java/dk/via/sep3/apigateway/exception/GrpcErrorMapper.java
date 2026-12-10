package dk.via.sep3.apigateway.exception;

import io.grpc.StatusRuntimeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

// turns a gRPC error from a service into an HTTP answer with the service's own message
public final class GrpcErrorMapper {
  private GrpcErrorMapper() {
  }

  public static ResponseEntity<Map<String, String>> toResponse(StatusRuntimeException e) {
    HttpStatus status = switch (e.getStatus().getCode()) {
      case INVALID_ARGUMENT -> HttpStatus.BAD_REQUEST;
      case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
      case PERMISSION_DENIED -> HttpStatus.FORBIDDEN;
      case NOT_FOUND -> HttpStatus.NOT_FOUND;
      case FAILED_PRECONDITION, ALREADY_EXISTS -> HttpStatus.CONFLICT;
      case UNAVAILABLE, DEADLINE_EXCEEDED -> HttpStatus.SERVICE_UNAVAILABLE;
      default -> HttpStatus.INTERNAL_SERVER_ERROR;
    };
    String message = e.getStatus().getDescription();
    if (status == HttpStatus.SERVICE_UNAVAILABLE || message == null) {
      message = "The system is not available right now. Please try again later.";
    }
    return ResponseEntity.status(status).body(Map.of("message", message));
  }
}
