package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.dto.SaveFitnessClassDTO;
import dk.via.sep3.apigateway.service.FitnessClassService;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/classes")
public class FitnessClassController {
  private final FitnessClassService fitnessClassService;

  @Autowired
  public FitnessClassController(FitnessClassService fitnessClassService) {
    this.fitnessClassService = fitnessClassService;
  }

  // every logged-in user; without dates: today and the next 13 days (members can book 14 days ahead)
  @GetMapping({"", "/"})
  public ResponseEntity<?> getClasses(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Integer classTypeId, @RequestParam(required = false) Integer trainerId,
      @RequestParam(required = false) String status, HttpServletRequest request) {
    LocalDate start = from != null ? from : LocalDate.now();
    LocalDate end = to != null ? to : start.plusDays(13);
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> fitnessClassService.getClasses(start, end, classTypeId, trainerId, status, me));
  }

  @RequiresRole("TRAINER")
  @GetMapping("/mine")
  public ResponseEntity<?> getMyClasses(HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> fitnessClassService.getClassesOfTrainer(me.userId()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<?> getClass(@PathVariable int id, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> fitnessClassService.getClass(id, me));
  }

  @RequiresRole({"TRAINER", "ADMIN"})
  @PostMapping({"", "/"})
  public ResponseEntity<?> addClass(@RequestBody SaveFitnessClassDTO fitnessClass, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return created(() -> fitnessClassService.addClass(fitnessClass, me));
  }

  @RequiresRole({"TRAINER", "ADMIN"})
  @PutMapping("/{id}")
  public ResponseEntity<?> updateClass(@PathVariable int id, @RequestBody SaveFitnessClassDTO fitnessClass,
      HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> fitnessClassService.updateClass(id, fitnessClass, me));
  }

  @RequiresRole({"TRAINER", "ADMIN"})
  @PutMapping("/{id}/cancel")
  public ResponseEntity<?> cancelClass(@PathVariable int id, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> fitnessClassService.cancelClass(id, me));
  }

  @RequiresRole({"TRAINER", "ADMIN"})
  @GetMapping("/{id}/participants")
  public ResponseEntity<?> getParticipants(@PathVariable int id, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> fitnessClassService.getParticipants(id, me));
  }
}
