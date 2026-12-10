namespace GymWeb.Models;

// what the API gateway sends; JSON camelCase is mapped to these names automatically

public record LoginResponse(string Token, DateTimeOffset ExpiresAt, int UserId, string Name, string Role);

public record NotificationDto(int Id, string Type, string Title, string Message, string CreatedAt, bool Read);

public record NotificationListDto(List<NotificationDto> Notifications, int UnreadCount);
