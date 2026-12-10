package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.dto.MyPlanDTO;
import dk.via.sep3.apigateway.dto.NewPlanRequestDTO;
import dk.via.sep3.apigateway.dto.PlanRequestDTO;
import dk.via.sep3.apigateway.dto.SavePlanDTO;
import dk.via.sep3.apigateway.dto.WorkoutPlanDTO;
import dk.via.sep3.apigateway.security.CurrentUser;

import java.util.List;

// the Workout Service trusts callerId and callerRole, so they always come from the login token
public interface WorkoutService {
  PlanRequestDTO sendPlanRequest(NewPlanRequestDTO request, CurrentUser member);

  MyPlanDTO getMyPlan(CurrentUser member);

  List<PlanRequestDTO> getAssignedRequests(CurrentUser user);

  PlanRequestDTO getPlanRequest(int id, CurrentUser user);

  WorkoutPlanDTO finishPlan(int requestId, SavePlanDTO plan, CurrentUser user);

  List<WorkoutPlanDTO> getAllPlans(Integer trainerId, String search, CurrentUser user);

  WorkoutPlanDTO getPlan(int id, CurrentUser user);

  WorkoutPlanDTO updatePlan(int id, SavePlanDTO plan, CurrentUser user);
}
