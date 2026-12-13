using GymWeb.Models;

namespace GymWeb.Services;

public class GatewayClassService(GatewayClient api) : IClassService
{
    public Task<List<ClassDto>> GetMyClassesAsync() => api.GetAsync<List<ClassDto>>("/api/v1/classes/mine");

    public Task<List<ClassDto>> GetClassesAsync(DateTime from, DateTime to) =>
        api.GetAsync<List<ClassDto>>($"/api/v1/classes?from={ApiDates.ToApi(from)}&to={ApiDates.ToApi(to)}");

    public Task<ClassDto> GetClassAsync(int id) => api.GetAsync<ClassDto>($"/api/v1/classes/{id}");

    public Task<ClassDto> AddClassAsync(SaveClassRequest c) => api.PostAsync<ClassDto>("/api/v1/classes", c);

    public Task<ClassDto> UpdateClassAsync(int id, SaveClassRequest c) =>
        api.PutAsync<ClassDto>($"/api/v1/classes/{id}", c);

    public Task CancelClassAsync(int id) => api.PutAsync<ClassDto>($"/api/v1/classes/{id}/cancel");

    public Task<ParticipantsDto> GetParticipantsAsync(int classId) =>
        api.GetAsync<ParticipantsDto>($"/api/v1/classes/{classId}/participants");

    public Task<List<ClassTypeDto>> GetClassTypesAsync(bool activeOnly = false) =>
        api.GetAsync<List<ClassTypeDto>>($"/api/v1/class-types/all?activeOnly={(activeOnly ? "true" : "false")}");

    public Task<ClassTypeDto> AddClassTypeAsync(SaveClassTypeRequest t) =>
        api.PostAsync<ClassTypeDto>("/api/v1/class-types", t);

    public Task<ClassTypeDto> UpdateClassTypeAsync(int id, SaveClassTypeRequest t) =>
        api.PutAsync<ClassTypeDto>($"/api/v1/class-types/{id}", t);
}
