package dk.via.sep3.workoutservice.service;

import dk.via.sep3.generated.CallerRequest;
import dk.via.sep3.generated.Exercise;
import dk.via.sep3.generated.FinishPlanRequest;
import dk.via.sep3.generated.GetAllPlansRequest;
import dk.via.sep3.generated.GetByIdRequest;
import dk.via.sep3.generated.MemberPlanRequest;
import dk.via.sep3.generated.MyPlanResponse;
import dk.via.sep3.generated.NewPlanRequest;
import dk.via.sep3.generated.PlanRequest;
import dk.via.sep3.generated.PlanRequestListResponse;
import dk.via.sep3.generated.PlanRequestResponse;
import dk.via.sep3.generated.UpdatePlanRequest;
import dk.via.sep3.generated.WorkoutPlan;
import dk.via.sep3.generated.WorkoutPlanListResponse;
import dk.via.sep3.generated.WorkoutPlanResponse;
import dk.via.sep3.generated.WorkoutServiceGrpc;
import dk.via.sep3.workoutservice.dto.ExerciseDTO;
import dk.via.sep3.workoutservice.dto.MyPlanDTO;
import dk.via.sep3.workoutservice.dto.NewPlanRequestDTO;
import dk.via.sep3.workoutservice.dto.PlanRequestDTO;
import dk.via.sep3.workoutservice.dto.SavePlanDTO;
import dk.via.sep3.workoutservice.dto.WorkoutPlanDTO;
import dk.via.sep3.workoutservice.exception.GymException;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.grpc.server.service.GrpcService;

import java.util.ArrayList;
import java.util.List;

@GrpcService
public class GrpcWorkoutServer extends WorkoutServiceGrpc.WorkoutServiceImplBase {
  private final WorkoutPlanService workoutPlanService;

  @Autowired
  public GrpcWorkoutServer(WorkoutPlanService workoutPlanService) {
    this.workoutPlanService = workoutPlanService;
  }

  @Override
  public void sendPlanRequest(NewPlanRequest request, StreamObserver<PlanRequestResponse> responseObserver) {
    try {
      PlanRequestDTO created = workoutPlanService.sendPlanRequest(new NewPlanRequestDTO(request.getMemberId(),
          request.getGoal(), request.getExperienceLevel(), request.getDaysPerWeek(), request.getLimitations(),
          request.getNotes()));
      responseObserver.onNext(PlanRequestResponse.newBuilder().setRequest(WorkoutMapper.toProto(created)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  @Override
  public void getMyPlan(MemberPlanRequest request, StreamObserver<MyPlanResponse> responseObserver) {
    try {
      MyPlanDTO myPlan = workoutPlanService.getMyPlan(request.getMemberId());
      MyPlanResponse.Builder builder = MyPlanResponse.newBuilder()
          .setHasPlan(myPlan.plan() != null)
          .setHasWaitingRequest(myPlan.hasWaitingRequest())
          .setCanRequestFrom(WorkoutMapper.text(myPlan.canRequestFrom()));
      if (myPlan.plan() != null) {
        builder.setPlan(WorkoutMapper.toProto(myPlan.plan()));
      }
      responseObserver.onNext(builder.build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  @Override
  public void getAssignedRequests(CallerRequest request, StreamObserver<PlanRequestListResponse> responseObserver) {
    try {
      PlanRequestListResponse.Builder builder = PlanRequestListResponse.newBuilder();
      for (PlanRequestDTO planRequest : workoutPlanService.getAssignedRequests(request.getCallerId(),
          request.getCallerRole())) {
        builder.addRequests(WorkoutMapper.toProto(planRequest));
      }
      responseObserver.onNext(builder.build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  @Override
  public void getPlanRequest(GetByIdRequest request, StreamObserver<PlanRequestResponse> responseObserver) {
    try {
      PlanRequestDTO planRequest = workoutPlanService.getPlanRequest(request.getId(), request.getCallerId(),
          request.getCallerRole());
      responseObserver.onNext(PlanRequestResponse.newBuilder().setRequest(WorkoutMapper.toProto(planRequest)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  @Override
  public void finishPlan(FinishPlanRequest request, StreamObserver<WorkoutPlanResponse> responseObserver) {
    try {
      SavePlanDTO plan = new SavePlanDTO(request.getCallerId(), request.getCallerRole(), request.getTitle(),
          request.getGoal(), request.getNotes(), WorkoutMapper.toDTOs(request.getExercisesList()));
      WorkoutPlanDTO finished = workoutPlanService.finishPlan(request.getRequestId(), plan);
      responseObserver.onNext(WorkoutPlanResponse.newBuilder().setPlan(WorkoutMapper.toProto(finished)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  @Override
  public void getAllPlans(GetAllPlansRequest request, StreamObserver<WorkoutPlanListResponse> responseObserver) {
    try {
      WorkoutPlanListResponse.Builder builder = WorkoutPlanListResponse.newBuilder();
      for (WorkoutPlanDTO plan : workoutPlanService.getAllPlans(request.getCallerId(), request.getCallerRole(),
          request.getTrainerId(), request.getSearch())) {
        builder.addPlans(WorkoutMapper.toProto(plan));
      }
      responseObserver.onNext(builder.build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  @Override
  public void getPlan(GetByIdRequest request, StreamObserver<WorkoutPlanResponse> responseObserver) {
    try {
      WorkoutPlanDTO plan = workoutPlanService.getPlan(request.getId(), request.getCallerId(),
          request.getCallerRole());
      responseObserver.onNext(WorkoutPlanResponse.newBuilder().setPlan(WorkoutMapper.toProto(plan)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  @Override
  public void updatePlan(UpdatePlanRequest request, StreamObserver<WorkoutPlanResponse> responseObserver) {
    try {
      SavePlanDTO plan = new SavePlanDTO(request.getCallerId(), request.getCallerRole(), request.getTitle(),
          request.getGoal(), request.getNotes(), WorkoutMapper.toDTOs(request.getExercisesList()));
      WorkoutPlanDTO updated = workoutPlanService.updatePlan(request.getPlanId(), plan);
      responseObserver.onNext(WorkoutPlanResponse.newBuilder().setPlan(WorkoutMapper.toProto(updated)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  private static class WorkoutMapper {
    static PlanRequest toProto(PlanRequestDTO r) {
      return PlanRequest.newBuilder()
          .setId(r.id())
          .setMemberId(r.memberId())
          .setMemberName(text(r.memberName()))
          .setTrainerId(r.trainerId())
          .setGoal(text(r.goal()))
          .setExperienceLevel(text(r.experienceLevel()))
          .setDaysPerWeek(r.daysPerWeek())
          .setLimitations(text(r.limitations()))
          .setNotes(text(r.notes()))
          .setStatus(text(r.status()))
          .setRequestedAt(text(r.requestedAt()))
          .setFinishedAt(text(r.finishedAt()))
          .build();
    }

    static WorkoutPlan toProto(WorkoutPlanDTO p) {
      WorkoutPlan.Builder builder = WorkoutPlan.newBuilder()
          .setId(p.id())
          .setMemberId(p.memberId())
          .setMemberName(text(p.memberName()))
          .setTrainerId(p.trainerId())
          .setTrainerName(text(p.trainerName()))
          .setTitle(text(p.title()))
          .setGoal(text(p.goal()))
          .setNotes(text(p.notes()))
          .setUpdatedAt(text(p.updatedAt()));
      for (ExerciseDTO e : p.exercises()) {
        Exercise.Builder exercise = Exercise.newBuilder()
            .setId(e.id() == null ? 0 : e.id())
            .setName(text(e.name()))
            .setSets(e.sets())
            .setRepetitions(e.repetitions())
            .setNotes(text(e.notes()));
        if (e.weight() != null) {
          exercise.setWeight(e.weight());
        }
        if (e.restPeriod() != null) {
          exercise.setRestPeriod(e.restPeriod());
        }
        builder.addExercises(exercise);
      }
      return builder.build();
    }

    static List<ExerciseDTO> toDTOs(List<Exercise> exercises) {
      List<ExerciseDTO> result = new ArrayList<>();
      for (Exercise e : exercises) {
        result.add(new ExerciseDTO(null, e.getName(), e.getSets(), e.getRepetitions(),
            e.hasWeight() ? e.getWeight() : null, e.hasRestPeriod() ? e.getRestPeriod() : null, e.getNotes()));
      }
      return result;
    }

    static String text(Object value) {
      return value == null ? "" : value.toString();
    }
  }
}
