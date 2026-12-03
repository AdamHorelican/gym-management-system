package dk.via.sep3.bookingservice.controller;

import dk.via.sep3.bookingservice.dto.CreateUserDTO;
import dk.via.sep3.bookingservice.dto.LoginDTO;
import dk.via.sep3.bookingservice.dto.MembershipDTO;
import dk.via.sep3.bookingservice.dto.UpdateUserDTO;
import dk.via.sep3.bookingservice.dto.UserDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.bookingservice.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@CrossOrigin("*")
// REST controller for users, login and memberships (for testing; the gateway uses gRPC)
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Accounts, login and memberships")
public class UserController {
  private final UserService userService;

  @Autowired
  public UserController(UserService userService) {
    this.userService = userService;
  }

  @Operation(summary = "Get all users", description = "Optional role: MEMBER, TRAINER or ADMIN")
  @GetMapping("/all")
  public List<UserDTO> getAllUsers(@RequestParam(required = false) String role) {
    return userService.getAllUsers(role);
  }

  @Operation(summary = "Get a single user", description = "Retrieve a single user by id")
  @GetMapping("/{id}")
  public ResponseEntity<UserDTO> getUserById(@PathVariable int id) {
    UserDTO user = userService.getUserById(id);
    if (user == null) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(user);
  }

  @Operation(summary = "Create a user", description = "Role MEMBER (needs membershipEndDate), TRAINER or ADMIN")
  @PostMapping("/")
  public ResponseEntity<?> createUser(@RequestBody CreateUserDTO user) {
    try {
      UserDTO created = userService.addUser(user);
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

  @Operation(summary = "Update a user", description = "Name, email, phone; for members also dateOfBirth and membershipEndDate")
  @PutMapping("/{id}")
  public ResponseEntity<?> updateUser(@PathVariable int id, @RequestBody UpdateUserDTO user) {
    try {
      userService.updateUser(id, user);
      return ResponseEntity.noContent().build();                       // 204
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Deactivate or activate a user", description = "A deactivated user can not log in, the data is kept")
  @PutMapping("/{id}/active")
  public ResponseEntity<?> setUserActive(@PathVariable int id, @RequestParam boolean active) {
    try {
      userService.setUserActive(id, active);
      return ResponseEntity.noContent().build();                       // 204
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Log in", description = "Checks email and password and returns the user")
  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody LoginDTO login) {
    try {
      return ResponseEntity.ok(userService.login(login.email(), login.password()));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Get a membership", description = "End date and classes left this week of a member")
  @GetMapping("/{id}/membership")
  public ResponseEntity<?> getMembership(@PathVariable int id) {
    try {
      MembershipDTO membership = userService.getMembership(id);
      return ResponseEntity.ok(membership);
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Pay and extend", description = "Adds 1 month to the membership (demo payment)")
  @PutMapping("/{id}/membership/extend")
  public ResponseEntity<?> extendMembership(@PathVariable int id) {
    try {
      MembershipDTO membership = userService.extendMembership(id);
      return ResponseEntity.ok(membership);
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }
}
