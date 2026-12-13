package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;

public class RuleViolationException extends GymException {
  public RuleViolationException(String message) {
    super(message);
  }

  @Override
  public Status getGrpcStatus() { return Status.FAILED_PRECONDITION; }
}
