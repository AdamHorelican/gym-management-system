package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.FitnessClassDTO;
import dk.via.sep3.bookingservice.dto.SaveFitnessClassDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.generated.CancelFitnessClassRequest;
import dk.via.sep3.generated.FitnessClass;
import dk.via.sep3.generated.FitnessClassListResponse;
import dk.via.sep3.generated.FitnessClassResponse;
import dk.via.sep3.generated.FitnessClassServiceGrpc;
import dk.via.sep3.generated.GetFitnessClassRequest;
import dk.via.sep3.generated.GetFitnessClassesByTrainerRequest;
import dk.via.sep3.generated.GetFitnessClassesRequest;
import dk.via.sep3.generated.SaveFitnessClassRequest;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.grpc.server.service.GrpcService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

// gRPC server for classes (proto/fitness_class.proto)
@GrpcService
public class GrpcFitnessClassServer extends FitnessClassServiceGrpc.FitnessClassServiceImplBase {
  private final FitnessClassService fitnessClassService;

  @Autowired
  public GrpcFitnessClassServer(FitnessClassService fitnessClassService) {
    this.fitnessClassService = fitnessClassService;
  }

  // rpc GetFitnessClass
  @Override
  public void getFitnessClass(GetFitnessClassRequest request, StreamObserver<FitnessClassResponse> responseObserver) {
    FitnessClassDTO fitnessClass = fitnessClassService.getClassById(request.getId());
    if (fitnessClass == null) {
      responseObserver.onError(Status.NOT_FOUND
          .withDescription("Class " + request.getId() + " does not exist.").asRuntimeException());
      return;
    }
    responseObserver.onNext(FitnessClassResponse.newBuilder()
        .setFitnessClass(FitnessClassMapper.toProto(fitnessClass)).build());
    responseObserver.onCompleted();
  }

  // rpc GetFitnessClasses
  @Override
  public void getFitnessClasses(GetFitnessClassesRequest request,
      StreamObserver<FitnessClassListResponse> responseObserver) {
    try {
      List<FitnessClassDTO> classes = fitnessClassService.getClasses(
          FitnessClassMapper.toDate(request.getFromDate()), FitnessClassMapper.toDate(request.getToDate()));
      responseObserver.onNext(FitnessClassMapper.toProto(classes));
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc GetFitnessClassesByTrainer
  @Override
  public void getFitnessClassesByTrainer(GetFitnessClassesByTrainerRequest request,
      StreamObserver<FitnessClassListResponse> responseObserver) {
    try {
      List<FitnessClassDTO> classes = fitnessClassService.getClassesByTrainer(request.getTrainerId());
      responseObserver.onNext(FitnessClassMapper.toProto(classes));
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc AddFitnessClass
  @Override
  public void addFitnessClass(SaveFitnessClassRequest request,
      StreamObserver<FitnessClassResponse> responseObserver) {
    try {
      FitnessClassDTO fitnessClass = fitnessClassService.addClass(FitnessClassMapper.toDTO(request));
      responseObserver.onNext(FitnessClassResponse.newBuilder()
          .setFitnessClass(FitnessClassMapper.toProto(fitnessClass)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc UpdateFitnessClass
  @Override
  public void updateFitnessClass(SaveFitnessClassRequest request,
      StreamObserver<FitnessClassResponse> responseObserver) {
    try {
      FitnessClassDTO fitnessClass = fitnessClassService.updateClass(request.getId(),
          FitnessClassMapper.toDTO(request));
      responseObserver.onNext(FitnessClassResponse.newBuilder()
          .setFitnessClass(FitnessClassMapper.toProto(fitnessClass)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc CancelFitnessClass
  @Override
  public void cancelFitnessClass(CancelFitnessClassRequest request,
      StreamObserver<FitnessClassResponse> responseObserver) {
    try {
      FitnessClassDTO fitnessClass = fitnessClassService.cancelClass(request.getId(), request.getCallerId());
      responseObserver.onNext(FitnessClassResponse.newBuilder()
          .setFitnessClass(FitnessClassMapper.toProto(fitnessClass)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // converts between the generated protobuf messages and our DTOs (protobuf does not accept null)
  private static class FitnessClassMapper {
    static FitnessClass toProto(FitnessClassDTO fitnessClass) {
      return FitnessClass.newBuilder()
          .setId(fitnessClass.id())
          .setClassTypeId(fitnessClass.classTypeId())
          .setClassTypeName(fitnessClass.classTypeName())
          .setTrainerId(fitnessClass.trainerId())
          .setTrainerName(fitnessClass.trainerName())
          .setDate(fitnessClass.date().toString())             // "2026-12-07"
          .setStartTime(fitnessClass.startTime().toString())   // "17:00"
          .setEndTime(fitnessClass.endTime().toString())
          .setCapacity(fitnessClass.capacity())
          .setStatus(fitnessClass.status())
          .setBooked(fitnessClass.booked())
          .setFreePlaces(fitnessClass.freePlaces())
          .setWaiting(fitnessClass.waiting())
          .build();
    }

    static FitnessClassListResponse toProto(List<FitnessClassDTO> classes) {
      FitnessClassListResponse.Builder builder = FitnessClassListResponse.newBuilder();
      for (FitnessClassDTO fitnessClass : classes) {
        builder.addFitnessClasses(toProto(fitnessClass));
      }
      return builder.build();
    }

    static SaveFitnessClassDTO toDTO(SaveFitnessClassRequest request) {
      return new SaveFitnessClassDTO(request.getCallerId(), request.getClassTypeId(), request.getTrainerId(),
          toDate(request.getDate()), toTime(request.getStartTime()), toTime(request.getEndTime()),
          request.getCapacity());
    }

    // "2026-12-07" -> LocalDate, "" -> null
    static LocalDate toDate(String text) {
      if (text.isBlank()) {
        return null;
      }
      try {
        return LocalDate.parse(text.trim());
      } catch (DateTimeParseException e) {
        throw new InvalidInputException("Dates must look like 2026-12-07, not " + text + ".");
      }
    }

    // "17:00" -> LocalTime, "" -> null
    static LocalTime toTime(String text) {
      if (text.isBlank()) {
        return null;
      }
      try {
        return LocalTime.parse(text.trim());
      } catch (DateTimeParseException e) {
        throw new InvalidInputException("Times must look like 17:00, not " + text + ".");
      }
    }
  }
}
