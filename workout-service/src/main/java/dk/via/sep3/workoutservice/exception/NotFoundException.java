package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

public class NotFoundException extends GymException {
  public NotFoundException(String message) {
    super(message);
  }

  @Override
  public HttpStatus getHttpStatus() { return HttpStatus.NOT_FOUND; }

  @Override
  public Status getGrpcStatus() { return Status.NOT_FOUND; }
}
