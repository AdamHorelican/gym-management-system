using GymNotification.Model;

namespace GymNotification.Repository;

public interface INotificationRepository
{
    Task<Notification> AddAsync(Notification notification);
    Task<List<Notification>> GetByMemberAsync(int memberId);
    Task<int> MarkAllAsReadAsync(int memberId);
}
