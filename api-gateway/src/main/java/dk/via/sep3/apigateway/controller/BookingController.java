package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.dto.ClassIdDTO;
import dk.via.sep3.apigateway.service.BookingService;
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

import java.util.Map;

// a member always books for themselves: the member id comes from the login token
@RestController
@RequestMapping("/api/v1/bookings")
@RequiresRole("MEMBER")
public class BookingController {
  private final BookingService bookingService;

  @Autowired
  public BookingController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @GetMapping("/me")
  public ResponseEntity<?> getMyBookings(HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> bookingService.getBookings(me.userId()));
  }

  @PostMapping({"", "/"})
  public ResponseEntity<?> bookClass(@RequestBody ClassIdDTO body, HttpServletRequest request) {
    if (body == null || body.classId() == null) {
      return ResponseEntity.badRequest().body(Map.of("message", "classId is required."));
    }
    CurrentUser me = AuthInterceptor.currentUser(request);
    return created(() -> bookingService.bookClass(me.userId(), body.classId()));
  }

  @DeleteMapping("/class/{classId}")
  public ResponseEntity<?> cancelBooking(@PathVariable int classId, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return noContent(() -> bookingService.cancelBooking(me.userId(), classId));
  }

  @PostMapping("/class/{classId}/check-in")
  public ResponseEntity<?> checkIn(@PathVariable int classId, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> bookingService.checkIn(me.userId(), classId));
  }
}
