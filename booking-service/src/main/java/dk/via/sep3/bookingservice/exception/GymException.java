package dk.via.sep3.bookingservice.exception;

import io.grpc.Status;

/** Base class for business errors. RuntimeException will make Spring roll back @Transactional methods. */
public abstract class GymException extends RuntimeException {
  protected GymException(String message) {
    super(message);
  }

  // the gRPC status the gRPC API answers with
  public abstract Status getGrpcStatus();
}
