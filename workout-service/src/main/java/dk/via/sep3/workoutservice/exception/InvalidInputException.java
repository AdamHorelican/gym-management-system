package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;

public class InvalidInputException extends GymException {
  public InvalidInputException(String message) {
    super(message);
  }

  @Override
  public Status getGrpcStatus() { return Status.INVALID_ARGUMENT; }
}
