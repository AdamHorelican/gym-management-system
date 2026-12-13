using GymWeb.Models;

namespace GymWeb.Services;

// the member pages; the logged-in member comes from the token, so no member id is sent
public interface IMemberService
{
    Task<List<ClassDto>> GetClassesAsync(DateTime from, DateTime to);
    Task<ClassDto> GetClassAsync(int id);
    Task<List<ClassTypeDto>> GetClassTypesAsync();

    Task<MembershipDto> GetMembershipAsync();
    Task<MembershipDto> ExtendMembershipAsync();

    Task<List<BookingDto>> GetBookingsAsync();
    Task<BookingDto> BookAsync(int classId);
    Task CancelBookingAsync(int classId);
    Task<BookingDto> CheckInAsync(int classId);

    Task<List<WaitingEntryDto>> GetWaitingListAsync();
    Task<WaitingEntryDto> JoinWaitingListAsync(int classId);
    Task LeaveWaitingListAsync(int classId);
}
