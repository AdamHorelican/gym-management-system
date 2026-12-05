package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

// the user's role may not do this
public class NotAllowedException extends GymException {
  public NotAllowedException(String message) {
    super(message);
  }

  @Override
  public HttpStatus getHttpStatus() { return HttpStatus.FORBIDDEN; }

  @Override
  public Status getGrpcStatus() { return Status.PERMISSION_DENIED; }
}
