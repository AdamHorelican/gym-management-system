package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.dto.ClassTypeDTO;
import dk.via.sep3.apigateway.service.ClassTypeService;
import dk.via.sep3.apigateway.security.AuthInterceptor;
import dk.via.sep3.apigateway.security.CurrentUser;
import dk.via.sep3.apigateway.security.RequiresRole;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static dk.via.sep3.apigateway.exception.GrpcErrorMapper.created;
import static dk.via.sep3.apigateway.exception.GrpcErrorMapper.noContent;
import static dk.via.sep3.apigateway.exception.GrpcErrorMapper.ok;

@RestController
@RequestMapping("/api/v1/class-types")
public class ClassTypeController {
  private final ClassTypeService classTypeService;

  @Autowired
  public ClassTypeController(ClassTypeService classTypeService) {
    this.classTypeService = classTypeService;
  }

  // every logged-in user: members filter by type, trainers choose a type when scheduling
  @GetMapping("/all")
  public ResponseEntity<?> getAllClassTypes(@RequestParam(defaultValue = "false") boolean activeOnly) {
    return ok(() -> classTypeService.getAllClassTypes(activeOnly));
  }

  @RequiresRole("ADMIN")
  @PostMapping({"", "/"})
  public ResponseEntity<?> addClassType(@RequestBody ClassTypeDTO classType) {
    return created(() -> classTypeService.addClassType(classType));
  }

  @RequiresRole("ADMIN")
  @PutMapping("/{id}")
  public ResponseEntity<?> updateClassType(@PathVariable int id, @RequestBody ClassTypeDTO classType) {
    return ok(() -> classTypeService.updateClassType(id, classType));
  }
}
