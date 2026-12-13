package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;

// a gym rule stops the action
public class RuleViolationException extends GymException {
  public RuleViolationException(String message) {
    super(message);
  }

  @Override
  public Status getGrpcStatus() { return Status.FAILED_PRECONDITION; }
}
