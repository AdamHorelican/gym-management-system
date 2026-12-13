using GymWeb.Models;

namespace GymWeb.Services;

public class GatewayMemberService(GatewayClient api) : IMemberService
{
    public Task<List<ClassDto>> GetClassesAsync(DateTime from, DateTime to) =>
        api.GetAsync<List<ClassDto>>($"/api/v1/classes?from={ApiDates.ToApi(from)}&to={ApiDates.ToApi(to)}");

    public Task<ClassDto> GetClassAsync(int id) => api.GetAsync<ClassDto>($"/api/v1/classes/{id}");

    public Task<List<ClassTypeDto>> GetClassTypesAsync() =>
        api.GetAsync<List<ClassTypeDto>>("/api/v1/class-types/all");

    public Task<MembershipDto> GetMembershipAsync() => api.GetAsync<MembershipDto>("/api/v1/membership/me");

    public Task<MembershipDto> ExtendMembershipAsync() =>
        api.PostAsync<MembershipDto>("/api/v1/membership/me/extend");

    public Task<List<BookingDto>> GetBookingsAsync() => api.GetAsync<List<BookingDto>>("/api/v1/bookings/me");

    public Task<BookingDto> BookAsync(int classId) => api.PostAsync<BookingDto>("/api/v1/bookings", new { classId });

    public Task CancelBookingAsync(int classId) => api.DeleteAsync($"/api/v1/bookings/class/{classId}");

    public Task<BookingDto> CheckInAsync(int classId) =>
        api.PostAsync<BookingDto>($"/api/v1/bookings/class/{classId}/check-in");

    public Task<List<WaitingEntryDto>> GetWaitingListAsync() =>
        api.GetAsync<List<WaitingEntryDto>>("/api/v1/waiting-list/me");

    public Task<WaitingEntryDto> JoinWaitingListAsync(int classId) =>
        api.PostAsync<WaitingEntryDto>("/api/v1/waiting-list", new { classId });

    public Task LeaveWaitingListAsync(int classId) => api.DeleteAsync($"/api/v1/waiting-list/class/{classId}");
}
