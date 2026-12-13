package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;

// a user, class, booking does not exist
public class NotFoundException extends GymException {
  public NotFoundException(String message) {
    super(message);
  }

  @Override
  public Status getGrpcStatus() { return Status.NOT_FOUND; }
}
