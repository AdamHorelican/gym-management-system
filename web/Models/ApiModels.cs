using System.Globalization;

namespace GymWeb.Models;

// what the API gateway sends; JSON camelCase is mapped to these names automatically

public record LoginResponse(string Token, DateTimeOffset ExpiresAt, int UserId, string Name, string Role);

public record NotificationDto(int Id, string Type, string Title, string Message, string CreatedAt, bool Read);

public record NotificationListDto(List<NotificationDto> Notifications, int UnreadCount);

public record ClassTypeDto(int Id, string Name, string Description, bool Active);

// MyStatus is only set for members: CAN_BOOK, BOOKED, WAITING, FULL, LIMIT_REACHED, MEMBERSHIP_ENDED, STARTED, CANCELLED
public record ClassDto(int Id, int ClassTypeId, string ClassTypeName, int TrainerId, string TrainerName, string Date,
    string StartTime, string EndTime, int Capacity, string Status, int Booked, int FreePlaces, int Waiting,
    string? MyStatus, int? MyPosition)
{
    public DateTime Start => ApiDates.Parse(Date, StartTime);
    public DateTime End => ApiDates.Parse(Date, EndTime);
    public bool Cancelled => Status == "CANCELLED";
    public string StatusText => Status switch { "CANCELLED" => "Cancelled", "FULL" => "Full", _ => "Open" };
}

public record BookingDto(int Id, int ClassId, string ClassTypeName, string TrainerName, string Date, string StartTime,
    string EndTime, int MemberId, string MemberName, string BookedAt, bool CheckedIn)
{
    public DateTime Start => ApiDates.Parse(Date, StartTime);
    public DateTime End => ApiDates.Parse(Date, EndTime);
}

public record WaitingEntryDto(int Id, int ClassId, string ClassTypeName, string Date, string StartTime, string EndTime,
    int MemberId, string MemberName, string JoinedAt, int Position)
{
    public DateTime Start => ApiDates.Parse(Date, StartTime);
    public DateTime End => ApiDates.Parse(Date, EndTime);
}

public record MembershipDto(int MemberId, string StartDate, string EndDate, bool Active, int ClassesUsedThisWeek,
    int ClassesLeftThisWeek)
{
    public DateTime End => DateTime.ParseExact(EndDate, "yyyy-MM-dd", CultureInfo.InvariantCulture);
    public int WeeklyLimit => ClassesUsedThisWeek + ClassesLeftThisWeek;
}

public static class ApiDates
{
    // the gateway sends dates as "2026-12-16" and times as "22:00" (or "22:00:30")
    public static DateTime Parse(string date, string time) =>
        DateTime.ParseExact($"{date} {time}", new[] { "yyyy-MM-dd HH:mm", "yyyy-MM-dd HH:mm:ss" },
            CultureInfo.InvariantCulture, DateTimeStyles.None);

    public static string ToApi(DateTime date) => date.ToString("yyyy-MM-dd", CultureInfo.InvariantCulture);

    public static DateTime? ParseDate(string? date) =>
        string.IsNullOrEmpty(date) ? null : DateTime.ParseExact(date, "yyyy-MM-dd", CultureInfo.InvariantCulture);

    public static string? ToApi(DateTime? date) => date == null ? null : ToApi(date.Value);

    public static DateTime Monday(DateTime d) => d.Date.AddDays(-(((int)d.DayOfWeek + 6) % 7));
}

public record UserDto(int Id, string Name, string Email, string Role, string Phone, bool Active,
    string? DateOfBirth, string? MembershipEndDate)
{
    public DateTime? MembershipEnd => ApiDates.ParseDate(MembershipEndDate);
    public DateTime? Birthday => ApiDates.ParseDate(DateOfBirth);
}

public record CreateUserRequest(string Role, string Name, string Email, string Phone, string Password,
    string? DateOfBirth, string? MembershipEndDate);

public record UpdateUserRequest(string Name, string Email, string Phone, string? DateOfBirth, string? MembershipEndDate);

public record SaveClassTypeRequest(string Name, string Description, bool? Active);

// TrainerId is only used when an admin schedules
public record SaveClassRequest(int ClassTypeId, int? TrainerId, string Date, string StartTime, string EndTime,
    int Capacity);

public record ParticipantsDto(List<BookingDto> Bookings, List<WaitingEntryDto> WaitingList);

public record PlanRequestDto(int Id, int MemberId, string MemberName, int TrainerId, string Goal,
    string ExperienceLevel, int DaysPerWeek, string? Limitations, string? Notes, string Status, string RequestedAt,
    string? FinishedAt)
{
    public DateTime Received => DateTime.Parse(RequestedAt, CultureInfo.InvariantCulture);
}

public record NewPlanRequest(string Goal, string ExperienceLevel, int DaysPerWeek, string Limitations, string Notes);

public record ExerciseDto(int? Id, string Name, int? Sets, int? Repetitions, double? Weight, int? RestPeriod,
    string? Notes);

public record WorkoutPlanDto(int Id, int MemberId, string MemberName, int TrainerId, string TrainerName, string Title,
    string? Goal, string? Notes, string UpdatedAt, List<ExerciseDto> Exercises)
{
    public DateTime Updated => DateTime.Parse(UpdatedAt, CultureInfo.InvariantCulture);
}

public record SavePlanRequest(string Title, string Goal, string Notes, List<ExerciseDto> Exercises);

// Plan is null if the member has no plan; CanRequestFrom is null if a new plan can be requested now
public record MyPlanDto(WorkoutPlanDto? Plan, bool HasWaitingRequest, string? CanRequestFrom);

public record ClassTypeStatisticsDto(int ClassTypeId, string ClassTypeName, int Classes, int Bookings, int CheckIns,
    int AttendanceRate, int AverageFullPercent, int AverageAge);

public record StatisticsDto(string? MostPopular, int TotalBookings, int AttendanceRate, int AverageAge,
    List<ClassTypeStatisticsDto> ClassTypes);
