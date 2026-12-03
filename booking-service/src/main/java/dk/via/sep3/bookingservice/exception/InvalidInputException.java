package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;
import org.springframework.http.HttpStatus;

// a value is missing or wrong, for example a capacity of 20
public class InvalidInputException extends GymException {
  public InvalidInputException(String message) {
    super(message);
  }

  @Override
  public HttpStatus getHttpStatus() { return HttpStatus.BAD_REQUEST; }

  @Override
  public Status getGrpcStatus() { return Status.INVALID_ARGUMENT; }
}
