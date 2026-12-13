package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;

// a value is missing or wrong
public class InvalidInputException extends GymException {
  public InvalidInputException(String message) {
    super(message);
  }

  @Override
  public Status getGrpcStatus() { return Status.INVALID_ARGUMENT; }
}
