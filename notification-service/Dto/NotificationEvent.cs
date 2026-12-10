namespace GymNotification.Dto;

public record NotificationEvent(
    string Type,
    int MemberId,
    string MemberName,
    string MemberEmail,
    string Title,
    string Message,
    DateTime CreatedAt);
