using GymWeb.Models;

namespace GymWeb.Services;

public interface IWorkoutService
{
    // member
    Task<MyPlanDto> GetMyPlanAsync();
    Task<PlanRequestDto> SendRequestAsync(NewPlanRequest request);

    // trainer
    Task<List<PlanRequestDto>> GetAssignedRequestsAsync();
    Task<PlanRequestDto> GetRequestAsync(int id);
    Task<WorkoutPlanDto> FinishPlanAsync(int requestId, SavePlanRequest plan);

    // trainer (own members) and admin (all)
    Task<List<WorkoutPlanDto>> GetPlansAsync();
    Task<WorkoutPlanDto> GetPlanAsync(int id);
    Task<WorkoutPlanDto> UpdatePlanAsync(int id, SavePlanRequest plan);
}
