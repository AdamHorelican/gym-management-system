using GymWeb.Models;

namespace GymWeb.Services;

public interface INotificationService
{
    Task<NotificationListDto> GetMyNotificationsAsync();
    Task MarkAllAsReadAsync();
}
