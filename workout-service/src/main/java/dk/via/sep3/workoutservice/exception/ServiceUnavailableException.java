package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;

public class ServiceUnavailableException extends GymException {
  public ServiceUnavailableException(String message) {
    super(message);
  }

  @Override
  public Status getGrpcStatus() { return Status.UNAVAILABLE; }
}
