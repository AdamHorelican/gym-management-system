package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

/** Base class for business errors. RuntimeException → Spring rolls back @Transactional methods. */
public abstract class GymException extends RuntimeException {
  protected GymException(String message) {
    super(message);
  }

  // the HTTP status the REST API answers with
  public abstract HttpStatus getHttpStatus();

  // the gRPC status the gRPC API answers with (the gateway turns it into an HTTP status)
  public abstract Status getGrpcStatus();
}
