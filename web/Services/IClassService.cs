using GymWeb.Models;

namespace GymWeb.Services;

// scheduling classes and class types (trainer and admin)
public interface IClassService
{
    Task<List<ClassDto>> GetMyClassesAsync();
    Task<List<ClassDto>> GetClassesAsync(DateTime from, DateTime to);
    Task<ClassDto> GetClassAsync(int id);
    Task<ClassDto> AddClassAsync(SaveClassRequest c);
    Task<ClassDto> UpdateClassAsync(int id, SaveClassRequest c);
    Task CancelClassAsync(int id);
    Task<ParticipantsDto> GetParticipantsAsync(int classId);

    Task<List<ClassTypeDto>> GetClassTypesAsync(bool activeOnly = false);
    Task<ClassTypeDto> AddClassTypeAsync(SaveClassTypeRequest t);
    Task<ClassTypeDto> UpdateClassTypeAsync(int id, SaveClassTypeRequest t);
}
