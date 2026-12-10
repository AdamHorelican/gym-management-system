package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.dto.CreateUserDTO;
import dk.via.sep3.apigateway.dto.UpdateUserDTO;
import dk.via.sep3.apigateway.service.UserService;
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
@RequestMapping("/api/v1/users")
@RequiresRole("ADMIN")
public class UserController {
  private final UserService userService;

  @Autowired
  public UserController(UserService userService) {
    this.userService = userService;
  }

  @GetMapping("/all")
  public ResponseEntity<?> getAllUsers(@RequestParam(required = false) String role,
      @RequestParam(required = false) String search) {
    return ok(() -> userService.getAllUsers(role, search));
  }

  @GetMapping("/{id}")
  public ResponseEntity<?> getUser(@PathVariable int id) {
    return ok(() -> userService.getUser(id));
  }

  @PostMapping({"", "/"})
  public ResponseEntity<?> addUser(@RequestBody CreateUserDTO user) {
    return created(() -> userService.addUser(user));
  }

  @PutMapping("/{id}")
  public ResponseEntity<?> updateUser(@PathVariable int id, @RequestBody UpdateUserDTO user) {
    return ok(() -> userService.updateUser(id, user));
  }

  // active=false deactivates the account, active=true activates it again
  @PutMapping("/{id}/active")
  public ResponseEntity<?> setUserActive(@PathVariable int id, @RequestParam boolean active) {
    return ok(() -> userService.setUserActive(id, active));
  }
}
