package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.dto.SavePlanDTO;
import dk.via.sep3.apigateway.service.WorkoutService;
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
@RequestMapping("/api/v1/workout-plans")
public class WorkoutPlanController {
  private final WorkoutService workoutService;

  @Autowired
  public WorkoutPlanController(WorkoutService workoutService) {
    this.workoutService = workoutService;
  }

  @RequiresRole("MEMBER")
  @GetMapping("/me")
  public ResponseEntity<?> getMyPlan(HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> workoutService.getMyPlan(me));
  }

  // a trainer gets their own members' plans, an admin all plans (trainerId and search are filters)
  @RequiresRole({"TRAINER", "ADMIN"})
  @GetMapping("/all")
  public ResponseEntity<?> getAllPlans(@RequestParam(required = false) Integer trainerId,
      @RequestParam(required = false) String search, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> workoutService.getAllPlans(trainerId, search, me));
  }

  @RequiresRole({"TRAINER", "ADMIN"})
  @GetMapping("/{id}")
  public ResponseEntity<?> getPlan(@PathVariable int id, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> workoutService.getPlan(id, me));
  }

  @RequiresRole({"TRAINER", "ADMIN"})
  @PutMapping("/{id}")
  public ResponseEntity<?> updatePlan(@PathVariable int id, @RequestBody SavePlanDTO plan,
      HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> workoutService.updatePlan(id, plan, me));
  }
}
