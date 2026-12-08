package dk.via.sep3.workoutservice.service;

import dk.via.sep3.workoutservice.dto.MyPlanDTO;
import dk.via.sep3.workoutservice.dto.NewPlanRequestDTO;
import dk.via.sep3.workoutservice.dto.PlanRequestDTO;
import dk.via.sep3.workoutservice.dto.SavePlanDTO;
import dk.via.sep3.workoutservice.dto.WorkoutPlanDTO;

import java.util.List;

// callerId and callerRole come from the login token in the API Gateway
public interface WorkoutPlanService {
  PlanRequestDTO sendPlanRequest(NewPlanRequestDTO request);

  MyPlanDTO getMyPlan(int memberId);

  List<PlanRequestDTO> getAssignedRequests(int callerId, String callerRole);

  PlanRequestDTO getPlanRequest(int requestId, int callerId, String callerRole);

  WorkoutPlanDTO finishPlan(int requestId, SavePlanDTO plan);

  List<WorkoutPlanDTO> getAllPlans(int callerId, String callerRole, Integer trainerId, String search);

  WorkoutPlanDTO getPlan(int planId, int callerId, String callerRole);

  WorkoutPlanDTO updatePlan(int planId, SavePlanDTO plan);
}
