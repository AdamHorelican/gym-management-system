package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.ClassTypeDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.generated.AddClassTypeRequest;
import dk.via.sep3.generated.ClassType;
import dk.via.sep3.generated.ClassTypeListResponse;
import dk.via.sep3.generated.ClassTypeResponse;
import dk.via.sep3.generated.ClassTypeServiceGrpc;
import dk.via.sep3.generated.GetAllClassTypesRequest;
import dk.via.sep3.generated.GetClassTypeRequest;
import dk.via.sep3.generated.UpdateClassTypeRequest;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.grpc.server.service.GrpcService;

// gRPC server for class types (proto/class_type.proto)
@GrpcService
public class GrpcClassTypeServer extends ClassTypeServiceGrpc.ClassTypeServiceImplBase {
  private final ClassTypeService classTypeService;

  @Autowired
  public GrpcClassTypeServer(ClassTypeService classTypeService) {
    this.classTypeService = classTypeService;
  }

  // rpc GetAllClassTypes
  @Override
  public void getAllClassTypes(GetAllClassTypesRequest request,
      StreamObserver<ClassTypeListResponse> responseObserver) {
    ClassTypeListResponse.Builder builder = ClassTypeListResponse.newBuilder();
    for (ClassTypeDTO classType : classTypeService.getAllClassTypes()) {
      builder.addClassTypes(ClassTypeMapper.toProto(classType));
    }
    responseObserver.onNext(builder.build());
    responseObserver.onCompleted();
  }

  // rpc GetClassType
  @Override
  public void getClassType(GetClassTypeRequest request, StreamObserver<ClassTypeResponse> responseObserver) {
    ClassTypeDTO classType = classTypeService.getClassTypeById(request.getId());
    if (classType == null) {
      responseObserver.onError(Status.NOT_FOUND
          .withDescription("Class type " + request.getId() + " does not exist.").asRuntimeException());
      return;
    }
    responseObserver.onNext(ClassTypeResponse.newBuilder().setClassType(ClassTypeMapper.toProto(classType)).build());
    responseObserver.onCompleted();
  }

  // rpc AddClassType
  @Override
  public void addClassType(AddClassTypeRequest request, StreamObserver<ClassTypeResponse> responseObserver) {
    try {
      ClassTypeDTO classType = classTypeService.addClassType(
          new ClassTypeDTO(null, request.getName(), request.getDescription(), true));
      responseObserver.onNext(ClassTypeResponse.newBuilder()
          .setClassType(ClassTypeMapper.toProto(classType)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc UpdateClassType
  @Override
  public void updateClassType(UpdateClassTypeRequest request, StreamObserver<ClassTypeResponse> responseObserver) {
    try {
      ClassTypeDTO classType = classTypeService.updateClassType(request.getId(),
          new ClassTypeDTO(request.getId(), request.getName(), request.getDescription(), request.getActive()));
      responseObserver.onNext(ClassTypeResponse.newBuilder()
          .setClassType(ClassTypeMapper.toProto(classType)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // converts our ClassTypeDTO into the generated ClassType message (protobuf does not accept null)
  private static class ClassTypeMapper {
    static ClassType toProto(ClassTypeDTO classType) {
      return ClassType.newBuilder()
          .setId(classType.id())
          .setName(classType.name() == null ? "" : classType.name())
          .setDescription(classType.description() == null ? "" : classType.description())
          .setActive(Boolean.TRUE.equals(classType.active()))
          .build();
    }
  }
}
