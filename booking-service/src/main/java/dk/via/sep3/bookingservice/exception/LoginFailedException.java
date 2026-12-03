package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

// wrong email or password, or the account is deactivated
public class LoginFailedException extends GymException {
  public LoginFailedException(String message) {
    super(message);
  }

  @Override
  public HttpStatus getHttpStatus() { return HttpStatus.UNAUTHORIZED; }

  @Override
  public Status getGrpcStatus() { return Status.UNAUTHENTICATED; }
}
