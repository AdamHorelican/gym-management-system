package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

public class RuleViolationException extends GymException {
  public RuleViolationException(String message) {
    super(message);
  }

  @Override
  public HttpStatus getHttpStatus() { return HttpStatus.CONFLICT; }

  @Override
  public Status getGrpcStatus() { return Status.FAILED_PRECONDITION; }
}
