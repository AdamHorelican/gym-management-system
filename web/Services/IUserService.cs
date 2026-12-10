using GymWeb.Models;

namespace GymWeb.Services;

public interface IUserService
{
    Task<List<AppUser>> GetUsersAsync();

    // Id 0 creates a new user; returns an error message, or null on success
    Task<string?> SaveUserAsync(AppUser user);

    Task<string?> SetActiveAsync(int id, bool active);
}
