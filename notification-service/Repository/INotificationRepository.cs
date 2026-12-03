using GymNotification.Model;

namespace GymNotification.Repository;

// reads and writes notifications in the Notification DB
public interface INotificationRepository
{
    Task<Notification> AddAsync(Notification notification);
    Task<List<Notification>> GetByMemberAsync(int memberId);
    Task<int> MarkAllAsReadAsync(int memberId);
}
