package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.ClassTypeDTO;

import java.util.List;

public interface ClassTypeService {
  // get all class types, also the deactivated ones
  List<ClassTypeDTO> getAllClassTypes();

  // get a class type by id (null if missing)
  ClassTypeDTO getClassTypeById(int id);

  // add a class type (it starts active)
  ClassTypeDTO addClassType(ClassTypeDTO classType);

  // change name and description, or deactivate / activate the class type
  ClassTypeDTO updateClassType(int id, ClassTypeDTO classType);
}
