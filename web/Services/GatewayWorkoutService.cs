using GymWeb.Models;

namespace GymWeb.Services;

public class GatewayWorkoutService(GatewayClient api) : IWorkoutService
{
    public Task<MyPlanDto> GetMyPlanAsync() => api.GetAsync<MyPlanDto>("/api/v1/workout-plans/me");

    public Task<PlanRequestDto> SendRequestAsync(NewPlanRequest request) =>
        api.PostAsync<PlanRequestDto>("/api/v1/plan-requests", request);

    public Task<List<PlanRequestDto>> GetAssignedRequestsAsync() =>
        api.GetAsync<List<PlanRequestDto>>("/api/v1/plan-requests/assigned");

    public Task<PlanRequestDto> GetRequestAsync(int id) => api.GetAsync<PlanRequestDto>($"/api/v1/plan-requests/{id}");

    public Task<WorkoutPlanDto> FinishPlanAsync(int requestId, SavePlanRequest plan) =>
        api.PostAsync<WorkoutPlanDto>($"/api/v1/plan-requests/{requestId}/plan", plan);

    public Task<List<WorkoutPlanDto>> GetPlansAsync() => api.GetAsync<List<WorkoutPlanDto>>("/api/v1/workout-plans/all");

    public Task<WorkoutPlanDto> GetPlanAsync(int id) => api.GetAsync<WorkoutPlanDto>($"/api/v1/workout-plans/{id}");

    public Task<WorkoutPlanDto> UpdatePlanAsync(int id, SavePlanRequest plan) =>
        api.PutAsync<WorkoutPlanDto>($"/api/v1/workout-plans/{id}", plan);
}
