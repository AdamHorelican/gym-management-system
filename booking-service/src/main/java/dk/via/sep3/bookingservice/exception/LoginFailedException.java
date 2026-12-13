package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;

// wrong email or password, or deactivated account
public class LoginFailedException extends GymException {
  public LoginFailedException(String message) {
    super(message);
  }

  @Override
  public Status getGrpcStatus() { return Status.UNAUTHENTICATED; }
}
