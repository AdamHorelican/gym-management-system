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

    public static DateTime Monday(DateTime d) => d.Date.AddDays(-(((int)d.DayOfWeek + 6) % 7));
}
