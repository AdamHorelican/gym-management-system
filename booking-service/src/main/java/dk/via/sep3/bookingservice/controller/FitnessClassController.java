package dk.via.sep3.bookingservice.controller;

import dk.via.sep3.bookingservice.dto.FitnessClassDTO;
import dk.via.sep3.bookingservice.dto.SaveFitnessClassDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.bookingservice.service.FitnessClassService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;

@CrossOrigin("*")
// REST controller for classes (for testing; the gateway uses gRPC)
@RestController
@RequestMapping("/api/v1/classes")
@Tag(name = "Classes", description = "Schedule, edit and cancel classes")
public class FitnessClassController {
  private final FitnessClassService fitnessClassService;

  @Autowired
  public FitnessClassController(FitnessClassService fitnessClassService) {
    this.fitnessClassService = fitnessClassService;
  }

  @Operation(summary = "Get the classes between two dates", description = "Dates like 2026-12-07, both included")
  @GetMapping("/all")
  public ResponseEntity<?> getClasses(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    try {
      return ResponseEntity.ok(fitnessClassService.getClasses(from, to));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Get a single class", description = "Retrieve a single class by id")
  @GetMapping("/{id}")
  public ResponseEntity<FitnessClassDTO> getClassById(@PathVariable int id) {
    FitnessClassDTO fitnessClass = fitnessClassService.getClassById(id);
    if (fitnessClass == null) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(fitnessClass);
  }

  @Operation(summary = "Get the classes of a trainer", description = "All classes the trainer teaches")
  @GetMapping("/trainer/{trainerId}")
  public ResponseEntity<?> getClassesByTrainer(@PathVariable int trainerId) {
    try {
      return ResponseEntity.ok(fitnessClassService.getClassesByTrainer(trainerId));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Schedule a class",
      description = "callerId = the logged-in trainer or admin; times like 17:00; an admin also sends trainerId")
  @PostMapping("/")
  public ResponseEntity<?> createClass(@RequestBody SaveFitnessClassDTO fitnessClass) {
    try {
      FitnessClassDTO created = fitnessClassService.addClass(fitnessClass);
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

  @Operation(summary = "Edit a class", description = "A trainer can only edit their own classes")
  @PutMapping("/{id}")
  public ResponseEntity<?> updateClass(@PathVariable int id, @RequestBody SaveFitnessClassDTO fitnessClass) {
    try {
      fitnessClassService.updateClass(id, fitnessClass);
      return ResponseEntity.noContent().build();                       // 204
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Cancel a class", description = "Removes the bookings and the waiting list and notifies the booked members")
  @PutMapping("/{id}/cancel")
  public ResponseEntity<?> cancelClass(@PathVariable int id, @RequestParam int callerId) {
    try {
      fitnessClassService.cancelClass(id, callerId);
      return ResponseEntity.noContent().build();                       // 204
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }
}
