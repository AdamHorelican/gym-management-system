package dk.via.sep3.bookingservice.controller;

import dk.via.sep3.bookingservice.dto.ClassTypeDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.bookingservice.service.ClassTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@CrossOrigin("*")
// REST controller for class types (for testing; the gateway uses gRPC)
@RestController
@RequestMapping("/api/v1/class-types")
@Tag(name = "Class types", description = "Yoga, Karate, Pilates...")
public class ClassTypeController {
  private final ClassTypeService classTypeService;

  @Autowired
  public ClassTypeController(ClassTypeService classTypeService) {
    this.classTypeService = classTypeService;
  }

  @Operation(summary = "Get all class types", description = "Also the deactivated ones")
  @GetMapping("/all")
  public List<ClassTypeDTO> getAllClassTypes() {
    return classTypeService.getAllClassTypes();
  }

  @Operation(summary = "Get a single class type", description = "Retrieve a single class type by id")
  @GetMapping("/{id}")
  public ResponseEntity<ClassTypeDTO> getClassTypeById(@PathVariable int id) {
    ClassTypeDTO classType = classTypeService.getClassTypeById(id);
    if (classType == null) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(classType);
  }

  @Operation(summary = "Create a class type", description = "Name and description; a new class type is active")
  @PostMapping("/")
  public ResponseEntity<?> createClassType(@RequestBody ClassTypeDTO classType) {
    try {
      ClassTypeDTO created = classTypeService.addClassType(classType);
      URI location = ServletUriComponentsBuilder
          .fromCurrentRequest()
          .path("/{id}")
          .buildAndExpand(created.id())
          .toUri();
      return ResponseEntity.created(location).body(created);         // 201
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Update a class type", description = "Name, description and active (false = deactivate)")
  @PutMapping("/{id}")
  public ResponseEntity<?> updateClassType(@PathVariable int id, @RequestBody ClassTypeDTO classType) {
    try {
      classTypeService.updateClassType(id, classType);
      return ResponseEntity.noContent().build();                       // 204
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }
}
