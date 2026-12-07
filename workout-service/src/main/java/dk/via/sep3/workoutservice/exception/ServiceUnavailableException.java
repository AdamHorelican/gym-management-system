package dk.via.sep3.workoutservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

public class ServiceUnavailableException extends GymException {
  public ServiceUnavailableException(String message) {
    super(message);
  }

  @Override
  public HttpStatus getHttpStatus() { return HttpStatus.SERVICE_UNAVAILABLE; }

  @Override
  public Status getGrpcStatus() { return Status.UNAVAILABLE; }
}
