using GymNotification.Data;
using GymNotification.Model;
using Microsoft.EntityFrameworkCore;

namespace GymNotification.Repository;

public class NotificationRepository : INotificationRepository
{
    private readonly NotificationDbContext context;

    public NotificationRepository(NotificationDbContext context)
    {
        this.context = context;
    }

    // save a new notification
    public async Task<Notification> AddAsync(Notification notification)
    {
        context.Notifications.Add(notification);
        await context.SaveChangesAsync();
        return notification;
    }

    // all notifications of one member, newest first
    public async Task<List<Notification>> GetByMemberAsync(int memberId)
    {
        return await context.Notifications
            .Where(n => n.MemberId == memberId)
            .OrderByDescending(n => n.CreatedAt)
            .ThenByDescending(n => n.Id)
            .ToListAsync();
    }

    // mark every unread notification of the member as read; returns how many were changed
    public async Task<int> MarkAllAsReadAsync(int memberId)
    {
        return await context.Notifications
            .Where(n => n.MemberId == memberId && !n.IsRead)
            .ExecuteUpdateAsync(setters => setters.SetProperty(n => n.IsRead, true));
    }
}
