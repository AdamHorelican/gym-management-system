package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

public class NotAllowedException extends GymException {
  public NotAllowedException(String message) {
    super(message);
  }

  @Override
  public HttpStatus getHttpStatus() { return HttpStatus.FORBIDDEN; }

  @Override
  public Status getGrpcStatus() { return Status.PERMISSION_DENIED; }
}
