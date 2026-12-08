package dk.via.sep3.workoutservice.controller;

import dk.via.sep3.workoutservice.dto.SavePlanDTO;
import dk.via.sep3.workoutservice.exception.GymException;
import dk.via.sep3.workoutservice.service.WorkoutPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// REST only for testing in Swagger, the API Gateway uses gRPC
@CrossOrigin("*")
@RestController
@RequestMapping("/api/v1/workout-plans")
@Tag(name = "Workout plans", description = "The plans members follow in the gym")
public class WorkoutPlanController {
  private final WorkoutPlanService workoutPlanService;

  @Autowired
  public WorkoutPlanController(WorkoutPlanService workoutPlanService) {
    this.workoutPlanService = workoutPlanService;
  }

  @Operation(summary = "Get a member's own plan", description = "Also if a request is waiting and from when a new plan can be requested")
  @GetMapping("/member/{memberId}")
  public ResponseEntity<?> getMyPlan(@PathVariable int memberId) {
    try {
      return ResponseEntity.ok(workoutPlanService.getMyPlan(memberId));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Get all plans", description = "A trainer sees their own members' plans, an admin all")
  @GetMapping("/all")
  public ResponseEntity<?> getAllPlans(@RequestParam int callerId, @RequestParam String callerRole,
      @RequestParam(required = false) Integer trainerId, @RequestParam(required = false) String search) {
    try {
      return ResponseEntity.ok(workoutPlanService.getAllPlans(callerId, callerRole, trainerId, search));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Get a single plan", description = "A trainer only their own members' plans, an admin any")
  @GetMapping("/{id}")
  public ResponseEntity<?> getPlan(@PathVariable int id, @RequestParam int callerId,
      @RequestParam String callerRole) {
    try {
      return ResponseEntity.ok(workoutPlanService.getPlan(id, callerId, callerRole));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Update a plan", description = "Title, goal, notes and exercises")
  @PutMapping("/{id}")
  public ResponseEntity<?> updatePlan(@PathVariable int id, @RequestBody SavePlanDTO plan) {
    try {
      workoutPlanService.updatePlan(id, plan);
      return ResponseEntity.noContent().build();
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }
}
