package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.config.GrpcClientConfig;
import dk.via.sep3.apigateway.dto.ClassTypeDTO;
import dk.via.sep3.generated.AddClassTypeRequest;
import dk.via.sep3.generated.ClassType;
import dk.via.sep3.generated.ClassTypeServiceGrpc;
import dk.via.sep3.generated.GetAllClassTypesRequest;
import dk.via.sep3.generated.GetClassTypeRequest;
import dk.via.sep3.generated.UpdateClassTypeRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class ClassTypeServiceImpl implements ClassTypeService {
  private final ClassTypeServiceGrpc.ClassTypeServiceBlockingStub classTypeStub;

  @Autowired
  public ClassTypeServiceImpl(ClassTypeServiceGrpc.ClassTypeServiceBlockingStub classTypeStub) {
    this.classTypeStub = classTypeStub;
  }

  @Override
  public List<ClassTypeDTO> getAllClassTypes(boolean activeOnly) {
    List<ClassTypeDTO> classTypes = new ArrayList<>();
    for (ClassType classType : stub().getAllClassTypes(GetAllClassTypesRequest.newBuilder().build())
        .getClassTypesList()) {
      if (!activeOnly || classType.getActive()) {
        classTypes.add(mapToClassTypeDTO(classType));
      }
    }
    return classTypes;
  }

  @Override
  public ClassTypeDTO addClassType(ClassTypeDTO classType) {
    AddClassTypeRequest request = AddClassTypeRequest.newBuilder()
        .setName(text(classType.name()))
        .setDescription(text(classType.description()))
        .build();
    return mapToClassTypeDTO(stub().addClassType(request).getClassType());
  }

  @Override
  public ClassTypeDTO updateClassType(int id, ClassTypeDTO classType) {
    // in protobuf a missing bool is false, so an edit without "active" would deactivate the class type
    boolean active = classType.active() != null
        ? classType.active()
        : stub().getClassType(GetClassTypeRequest.newBuilder().setId(id).build()).getClassType().getActive();
    UpdateClassTypeRequest request = UpdateClassTypeRequest.newBuilder()
        .setId(id)
        .setName(text(classType.name()))
        .setDescription(text(classType.description()))
        .setActive(active)
        .build();
    return mapToClassTypeDTO(stub().updateClassType(request).getClassType());
  }

  private ClassTypeServiceGrpc.ClassTypeServiceBlockingStub stub() {
    return classTypeStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS);
  }

  private String text(String value) {
    return value == null ? "" : value;
  }

  private ClassTypeDTO mapToClassTypeDTO(ClassType classType) {
    return new ClassTypeDTO(classType.getId(), classType.getName(), classType.getDescription(),
        classType.getActive());
  }
}
