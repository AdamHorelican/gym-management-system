package dk.via.sep3.workoutservice.controller;

import dk.via.sep3.workoutservice.dto.NewPlanRequestDTO;
import dk.via.sep3.workoutservice.dto.PlanRequestDTO;
import dk.via.sep3.workoutservice.dto.SavePlanDTO;
import dk.via.sep3.workoutservice.dto.WorkoutPlanDTO;
import dk.via.sep3.workoutservice.exception.GymException;
import dk.via.sep3.workoutservice.service.WorkoutPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// REST only for testing in Swagger, the API Gateway uses gRPC
@CrossOrigin("*")
@RestController
@RequestMapping("/api/v1/plan-requests")
@Tag(name = "Plan requests", description = "Members ask for a workout plan, trainers answer them")
public class PlanRequestController {
  private final WorkoutPlanService workoutPlanService;

  @Autowired
  public PlanRequestController(WorkoutPlanService workoutPlanService) {
    this.workoutPlanService = workoutPlanService;
  }

  @Operation(summary = "Send a plan request", description = "Goal, experience level and days per week are required")
  @PostMapping("/")
  public ResponseEntity<?> sendPlanRequest(@RequestBody NewPlanRequestDTO request) {
    try {
      return ResponseEntity.status(HttpStatus.CREATED).body(workoutPlanService.sendPlanRequest(request));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Get the requests given to a trainer", description = "Waiting requests first")
  @GetMapping("/assigned")
  public ResponseEntity<?> getAssignedRequests(@RequestParam int callerId, @RequestParam String callerRole) {
    try {
      return ResponseEntity.ok(workoutPlanService.getAssignedRequests(callerId, callerRole));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Get a single request", description = "A trainer only their own, an admin any")
  @GetMapping("/{id}")
  public ResponseEntity<?> getPlanRequest(@PathVariable int id, @RequestParam int callerId,
      @RequestParam String callerRole) {
    try {
      PlanRequestDTO request = workoutPlanService.getPlanRequest(id, callerId, callerRole);
      return ResponseEntity.ok(request);
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }

  @Operation(summary = "Finish the plan for a request", description = "Replaces the member's old plan and notifies the member")
  @PostMapping("/{id}/plan")
  public ResponseEntity<?> finishPlan(@PathVariable int id, @RequestBody SavePlanDTO plan) {
    try {
      WorkoutPlanDTO finished = workoutPlanService.finishPlan(id, plan);
      return ResponseEntity.status(HttpStatus.CREATED).body(finished);
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }
}
