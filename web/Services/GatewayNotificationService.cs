using GymWeb.Models;

namespace GymWeb.Services;

public class GatewayNotificationService(GatewayClient api) : INotificationService
{
    public Task<NotificationListDto> GetMyNotificationsAsync() =>
        api.GetAsync<NotificationListDto>("/api/v1/notifications/me");

    public Task MarkAllAsReadAsync() => api.PutAsync<object>("/api/v1/notifications/me/read-all");
}
