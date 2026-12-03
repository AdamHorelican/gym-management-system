package dk.via.sep3.bookingservice.controller;

import dk.via.sep3.bookingservice.dto.MemberClassDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.bookingservice.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin("*")
// REST controller for waiting lists (for testing; the gateway uses gRPC)
@RestController
@RequestMapping("/api/v1/waiting-list")
@Tag(name = "Waiting list", description = "Join, leave and see the position")
public class WaitingListController {
  private final BookingService bookingService;

  @Autowired
  public WaitingListController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @Operation(summary = "Join the waiting list of a full class", description = "Returns the position")
  @PostMapping("/")
  public ResponseEntity<?> joinWaitingList(@RequestBody MemberClassDTO entry) {
    if (entry.memberId() == null || entry.classId() == null) {
      return ResponseEntity.badRequest().body("memberId and classId are required.");   // 400
    }
    try {
      return ResponseEntity.status(HttpStatus.CREATED)               // 201
          .body(bookingService.joinWaitingList(entry.memberId(), entry.classId()));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Leave a waiting list", description = "The members behind move up one position")
  @DeleteMapping("/")
  public ResponseEntity<?> leaveWaitingList(@RequestParam int memberId, @RequestParam int classId) {
    try {
      bookingService.leaveWaitingList(memberId, classId);
      return ResponseEntity.noContent().build();                       // 204
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Get the waiting lists of a member", description = "With the position on each list")
  @GetMapping("/member/{memberId}")
  public ResponseEntity<?> getWaitingListForMember(@PathVariable int memberId) {
    try {
      return ResponseEntity.ok(bookingService.getWaitingListForMember(memberId));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }
}
