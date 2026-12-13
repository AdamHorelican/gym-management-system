package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;

public class NotFoundException extends GymException {
  public NotFoundException(String message) {
    super(message);
  }

  @Override
  public Status getGrpcStatus() { return Status.NOT_FOUND; }
}
