package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;

public class NotAllowedException extends GymException {
  public NotAllowedException(String message) {
    super(message);
  }

  @Override
  public Status getGrpcStatus() { return Status.PERMISSION_DENIED; }
}
