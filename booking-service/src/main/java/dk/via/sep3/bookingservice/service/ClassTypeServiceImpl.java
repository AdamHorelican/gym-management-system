package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.ClassTypeDTO;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.bookingservice.exception.NotFoundException;
import dk.via.sep3.bookingservice.exception.RuleViolationException;
import dk.via.sep3.bookingservice.model.ClassType;
import dk.via.sep3.bookingservice.repository.ClassTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ClassTypeServiceImpl implements ClassTypeService {
  private static final Logger log = LoggerFactory.getLogger(ClassTypeServiceImpl.class);

  private final ClassTypeRepository classTypeRepository;

  @Autowired
  public ClassTypeServiceImpl(ClassTypeRepository classTypeRepository) {
    this.classTypeRepository = classTypeRepository;
  }

  @Override
  public List<ClassTypeDTO> getAllClassTypes() {
    List<ClassTypeDTO> classTypes = new ArrayList<>();
    for (ClassType classType : classTypeRepository.findAll(Sort.by("name"))) {
      classTypes.add(mapToClassTypeDTO(classType));
    }
    return classTypes;
  }

  @Override
  public ClassTypeDTO getClassTypeById(int id) {
    ClassType classType = classTypeRepository.findById(id).orElse(null);
    if (classType == null) {
      return null;
    }
    return mapToClassTypeDTO(classType);
  }

  @Override
  @Transactional
  public ClassTypeDTO addClassType(ClassTypeDTO dto) {
    checkName(dto.name(), null);
    ClassType classType = new ClassType(null, dto.name().trim(), descriptionOf(dto), true);
    classType = classTypeRepository.save(classType);
    log.info("Added {}", classType);
    return mapToClassTypeDTO(classType);
  }

  @Override
  @Transactional
  public ClassTypeDTO updateClassType(int id, ClassTypeDTO dto) {
    ClassType classType = classTypeRepository.findById(id).orElse(null);
    if (classType == null) {
      throw new NotFoundException("Class type " + id + " does not exist.");
    }
    checkName(dto.name(), classType.getClassTypeId());
    classType.setName(dto.name().trim());
    classType.setDescription(descriptionOf(dto));
    // a deactivated class type can not be used for new classes, but scheduled classes stay
    if (dto.active() != null) {
      classType.setActive(dto.active());
    }
    classTypeRepository.save(classType);
    log.info("Updated {}", classType);
    return mapToClassTypeDTO(classType);
  }

  // a name is required and must be unique (another class type than classTypeId may not have it)
  private void checkName(String name, Integer classTypeId) {
    if (name == null || name.isBlank()) {
      throw new InvalidInputException("Give the class type a name.");
    }
    ClassType sameName = classTypeRepository.findByNameIgnoreCase(name.trim());
    if (sameName != null && !sameName.getClassTypeId().equals(classTypeId)) {
      throw new RuleViolationException("A class type called " + name.trim() + " already exists.");
    }
  }

  private String descriptionOf(ClassTypeDTO dto) {
    return dto.description() == null ? "" : dto.description().trim();
  }

  private ClassTypeDTO mapToClassTypeDTO(ClassType classType) {
    return new ClassTypeDTO(classType.getClassTypeId(), classType.getName(), classType.getDescription(),
        classType.isActive());
  }
}
