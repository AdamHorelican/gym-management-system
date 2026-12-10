using GymWeb.Models;

namespace GymWeb.Services;

// admin only
public interface IUserService
{
    Task<List<UserDto>> GetUsersAsync(string? role = null);
    Task<UserDto> GetUserAsync(int id);
    Task<UserDto> CreateUserAsync(CreateUserRequest user);
    Task<UserDto> UpdateUserAsync(int id, UpdateUserRequest user);
    Task<UserDto> SetActiveAsync(int id, bool active);
}
