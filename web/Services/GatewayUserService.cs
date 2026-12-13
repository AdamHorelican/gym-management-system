using GymWeb.Models;

namespace GymWeb.Services;

public class GatewayUserService(GatewayClient api) : IUserService
{
    public Task<List<UserDto>> GetUsersAsync(string? role = null) =>
        api.GetAsync<List<UserDto>>(role == null ? "/api/v1/users/all" : $"/api/v1/users/all?role={role}");

    public Task<UserDto> GetUserAsync(int id) => api.GetAsync<UserDto>($"/api/v1/users/{id}");

    public Task<UserDto> CreateUserAsync(CreateUserRequest user) => api.PostAsync<UserDto>("/api/v1/users", user);

    public Task<UserDto> UpdateUserAsync(int id, UpdateUserRequest user) =>
        api.PutAsync<UserDto>($"/api/v1/users/{id}", user);

    public Task<UserDto> SetActiveAsync(int id, bool active) =>
        api.PutAsync<UserDto>($"/api/v1/users/{id}/active?active={(active ? "true" : "false")}");
}
