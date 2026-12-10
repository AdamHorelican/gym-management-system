package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.dto.NewPlanRequestDTO;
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
@RequestMapping("/api/v1/plan-requests")
public class PlanRequestController {
  private final WorkoutService workoutService;

  @Autowired
  public PlanRequestController(WorkoutService workoutService) {
    this.workoutService = workoutService;
  }

  @RequiresRole("MEMBER")
  @PostMapping({"", "/"})
  public ResponseEntity<?> sendPlanRequest(@RequestBody NewPlanRequestDTO body, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return created(() -> workoutService.sendPlanRequest(body, me));
  }

  @RequiresRole("TRAINER")
  @GetMapping("/assigned")
  public ResponseEntity<?> getAssignedRequests(HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> workoutService.getAssignedRequests(me));
  }

  @RequiresRole({"TRAINER", "ADMIN"})
  @GetMapping("/{id}")
  public ResponseEntity<?> getPlanRequest(@PathVariable int id, HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return ok(() -> workoutService.getPlanRequest(id, me));
  }

  // the trainer finishes the plan; the member's old plan is replaced and the member is notified
  @RequiresRole("TRAINER")
  @PostMapping("/{id}/plan")
  public ResponseEntity<?> finishPlan(@PathVariable int id, @RequestBody SavePlanDTO plan,
      HttpServletRequest request) {
    CurrentUser me = AuthInterceptor.currentUser(request);
    return created(() -> workoutService.finishPlan(id, plan, me));
  }
}
