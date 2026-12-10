using GymNotification.Dto;
using GymNotification.Model;

namespace GymNotification.Service;

public interface INotificationService
{
    Task HandleEventAsync(NotificationEvent notificationEvent);
    Task<List<Notification>> GetNotificationsAsync(int memberId);
    Task<int> MarkAllAsReadAsync(int memberId);
}
