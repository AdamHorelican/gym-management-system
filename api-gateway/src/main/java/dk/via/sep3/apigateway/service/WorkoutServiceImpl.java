package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.config.GrpcClientConfig;
import dk.via.sep3.apigateway.dto.ExerciseDTO;
import dk.via.sep3.apigateway.dto.MyPlanDTO;
import dk.via.sep3.apigateway.dto.NewPlanRequestDTO;
import dk.via.sep3.apigateway.dto.PlanRequestDTO;
import dk.via.sep3.apigateway.dto.SavePlanDTO;
import dk.via.sep3.apigateway.dto.WorkoutPlanDTO;
import dk.via.sep3.apigateway.security.CurrentUser;
import dk.via.sep3.generated.CallerRequest;
import dk.via.sep3.generated.Exercise;
import dk.via.sep3.generated.FinishPlanRequest;
import dk.via.sep3.generated.GetAllPlansRequest;
import dk.via.sep3.generated.GetByIdRequest;
import dk.via.sep3.generated.MemberPlanRequest;
import dk.via.sep3.generated.MyPlanResponse;
import dk.via.sep3.generated.NewPlanRequest;
import dk.via.sep3.generated.PlanRequest;
import dk.via.sep3.generated.UpdatePlanRequest;
import dk.via.sep3.generated.WorkoutPlan;
import dk.via.sep3.generated.WorkoutServiceGrpc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class WorkoutServiceImpl implements WorkoutService {
  private final WorkoutServiceGrpc.WorkoutServiceBlockingStub workoutStub;

  @Autowired
  public WorkoutServiceImpl(WorkoutServiceGrpc.WorkoutServiceBlockingStub workoutStub) {
    this.workoutStub = workoutStub;
  }

  @Override
  public PlanRequestDTO sendPlanRequest(NewPlanRequestDTO dto, CurrentUser member) {
    NewPlanRequest request = NewPlanRequest.newBuilder()
        .setMemberId(member.userId())
        .setGoal(text(dto.goal()))
        .setExperienceLevel(text(dto.experienceLevel()))
        .setDaysPerWeek(dto.daysPerWeek() == null ? 0 : dto.daysPerWeek())
        .setLimitations(text(dto.limitations()))
        .setNotes(text(dto.notes()))
        .build();
    return mapToRequestDTO(stub().sendPlanRequest(request).getRequest());
  }

  @Override
  public MyPlanDTO getMyPlan(CurrentUser member) {
    MyPlanResponse r = stub().getMyPlan(MemberPlanRequest.newBuilder().setMemberId(member.userId()).build());
    return new MyPlanDTO(r.getHasPlan() ? mapToPlanDTO(r.getPlan()) : null, r.getHasWaitingRequest(),
        orNull(r.getCanRequestFrom()));
  }

  @Override
  public List<PlanRequestDTO> getAssignedRequests(CurrentUser user) {
    List<PlanRequestDTO> requests = new ArrayList<>();
    for (PlanRequest r : stub().getAssignedRequests(CallerRequest.newBuilder().setCallerId(user.userId())
        .setCallerRole(user.role()).build()).getRequestsList()) {
      requests.add(mapToRequestDTO(r));
    }
    return requests;
  }

  @Override
  public PlanRequestDTO getPlanRequest(int id, CurrentUser user) {
    return mapToRequestDTO(stub().getPlanRequest(byId(id, user)).getRequest());
  }

  @Override
  public WorkoutPlanDTO finishPlan(int requestId, SavePlanDTO plan, CurrentUser user) {
    FinishPlanRequest request = FinishPlanRequest.newBuilder()
        .setRequestId(requestId)
        .setCallerId(user.userId())
        .setCallerRole(user.role())
        .setTitle(text(plan.title()))
        .setGoal(text(plan.goal()))
        .setNotes(text(plan.notes()))
        .addAllExercises(toProto(plan.exercises()))
        .build();
    return mapToPlanDTO(stub().finishPlan(request).getPlan());
  }

  @Override
  public List<WorkoutPlanDTO> getAllPlans(Integer trainerId, String search, CurrentUser user) {
    List<WorkoutPlanDTO> plans = new ArrayList<>();
    for (WorkoutPlan p : stub().getAllPlans(GetAllPlansRequest.newBuilder()
        .setCallerId(user.userId())
        .setCallerRole(user.role())
        .setTrainerId(trainerId == null ? 0 : trainerId)
        .setSearch(text(search))
        .build()).getPlansList()) {
      plans.add(mapToPlanDTO(p));
    }
    return plans;
  }

  @Override
  public WorkoutPlanDTO getPlan(int id, CurrentUser user) {
    return mapToPlanDTO(stub().getPlan(byId(id, user)).getPlan());
  }

  @Override
  public WorkoutPlanDTO updatePlan(int id, SavePlanDTO plan, CurrentUser user) {
    UpdatePlanRequest request = UpdatePlanRequest.newBuilder()
        .setPlanId(id)
        .setCallerId(user.userId())
        .setCallerRole(user.role())
        .setTitle(text(plan.title()))
        .setGoal(text(plan.goal()))
        .setNotes(text(plan.notes()))
        .addAllExercises(toProto(plan.exercises()))
        .build();
    return mapToPlanDTO(stub().updatePlan(request).getPlan());
  }

  private WorkoutServiceGrpc.WorkoutServiceBlockingStub stub() {
    return workoutStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS);
  }

  private GetByIdRequest byId(int id, CurrentUser user) {
    return GetByIdRequest.newBuilder().setId(id).setCallerId(user.userId()).setCallerRole(user.role()).build();
  }

  private List<Exercise> toProto(List<ExerciseDTO> exercises) {
    List<Exercise> result = new ArrayList<>();
    if (exercises == null) {
      return result;
    }
    for (ExerciseDTO e : exercises) {
      Exercise.Builder builder = Exercise.newBuilder()
          .setName(text(e.name()))
          .setSets(e.sets() == null ? 0 : e.sets())
          .setRepetitions(e.repetitions() == null ? 0 : e.repetitions())
          .setNotes(text(e.notes()));
      if (e.weight() != null) {
        builder.setWeight(e.weight());
      }
      if (e.restPeriod() != null) {
        builder.setRestPeriod(e.restPeriod());
      }
      result.add(builder.build());
    }
    return result;
  }

  private String text(String value) {
    return value == null ? "" : value;
  }

  private String orNull(String value) {
    return value.isEmpty() ? null : value;
  }

  private PlanRequestDTO mapToRequestDTO(PlanRequest r) {
    return new PlanRequestDTO(r.getId(), r.getMemberId(), r.getMemberName(), r.getTrainerId(), r.getGoal(),
        r.getExperienceLevel(), r.getDaysPerWeek(), orNull(r.getLimitations()), orNull(r.getNotes()), r.getStatus(),
        r.getRequestedAt(), orNull(r.getFinishedAt()));
  }

  private WorkoutPlanDTO mapToPlanDTO(WorkoutPlan p) {
    List<ExerciseDTO> exercises = new ArrayList<>();
    for (Exercise e : p.getExercisesList()) {
      exercises.add(new ExerciseDTO(e.getId(), e.getName(), e.getSets(), e.getRepetitions(),
          e.hasWeight() ? e.getWeight() : null, e.hasRestPeriod() ? e.getRestPeriod() : null, orNull(e.getNotes())));
    }
    return new WorkoutPlanDTO(p.getId(), p.getMemberId(), p.getMemberName(), p.getTrainerId(), p.getTrainerName(),
        p.getTitle(), orNull(p.getGoal()), orNull(p.getNotes()), p.getUpdatedAt(), exercises);
  }
}
