package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

/** Base class for business errors. RuntimeException will make Spring roll back @Transactional methods. */
public abstract class GymException extends RuntimeException {
  protected GymException(String message) {
    super(message);
  }

  public abstract HttpStatus getHttpStatus();

  public abstract Status getGrpcStatus();
}
