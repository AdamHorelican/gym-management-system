package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.dto.ClassTypeDTO;

import java.util.List;

public interface ClassTypeService {
  List<ClassTypeDTO> getAllClassTypes(boolean activeOnly);

  ClassTypeDTO addClassType(ClassTypeDTO classType);

  ClassTypeDTO updateClassType(int id, ClassTypeDTO classType);
}
