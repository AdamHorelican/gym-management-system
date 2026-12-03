package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

// a gym rule stops the action, for example the class is full or the weekly limit is reached
public class RuleViolationException extends GymException {
  public RuleViolationException(String message) {
    super(message);
  }

  @Override
  public HttpStatus getHttpStatus() { return HttpStatus.CONFLICT; }

  @Override
  public Status getGrpcStatus() { return Status.FAILED_PRECONDITION; }
}
