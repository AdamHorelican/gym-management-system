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
// REST controller for bookings and check-in (for testing; the gateway uses gRPC)
@RestController
@RequestMapping("/api/v1/bookings")
@Tag(name = "Bookings", description = "Book, cancel, check in and see the participants")
public class BookingController {
  private final BookingService bookingService;

  @Autowired
  public BookingController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @Operation(summary = "Book a class", description = "memberId = the logged-in member")
  @PostMapping("/")
  public ResponseEntity<?> bookClass(@RequestBody MemberClassDTO booking) {
    if (booking.memberId() == null || booking.classId() == null) {
      return ResponseEntity.badRequest().body("memberId and classId are required.");   // 400
    }
    try {
      return ResponseEntity.status(HttpStatus.CREATED)               // 201
          .body(bookingService.bookClass(booking.memberId(), booking.classId()));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Cancel a booking", description = "Possible until the class starts")
  @DeleteMapping("/")
  public ResponseEntity<?> cancelBooking(@RequestParam int memberId, @RequestParam int classId) {
    try {
      bookingService.cancelBooking(memberId, classId);
      return ResponseEntity.noContent().build();                       // 204
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Get the bookings of a member", description = "My bookings")
  @GetMapping("/member/{memberId}")
  public ResponseEntity<?> getBookingsForMember(@PathVariable int memberId) {
    try {
      return ResponseEntity.ok(bookingService.getBookingsForMember(memberId));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Check in", description = "From 15 minutes before the class starts until it ends")
  @PostMapping("/check-in")
  public ResponseEntity<?> checkIn(@RequestBody MemberClassDTO checkIn) {
    if (checkIn.memberId() == null || checkIn.classId() == null) {
      return ResponseEntity.badRequest().body("memberId and classId are required.");   // 400
    }
    try {
      return ResponseEntity.ok(bookingService.checkIn(checkIn.memberId(), checkIn.classId()));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Get the participants of a class", description = "Booked members and the waiting list")
  @GetMapping("/class/{classId}")
  public ResponseEntity<?> getParticipants(@PathVariable int classId) {
    try {
      return ResponseEntity.ok(bookingService.getParticipants(classId));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }
}
