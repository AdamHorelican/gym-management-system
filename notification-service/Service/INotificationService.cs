using GymNotification.Dto;
using GymNotification.Model;

namespace GymNotification.Service;

// the business logic of the Notification Service
public interface INotificationService
{
    Task HandleEventAsync(NotificationEvent notificationEvent);
    Task<List<Notification>> GetNotificationsAsync(int memberId);
    Task<int> MarkAllAsReadAsync(int memberId);
}
