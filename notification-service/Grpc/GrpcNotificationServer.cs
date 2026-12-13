using System.Globalization;
using Grpc.Core;
using GymNotification.Service;

namespace GymNotification.Grpc;

public class GrpcNotificationServer : NotificationService.NotificationServiceBase
{
    private readonly INotificationService notificationService;

    public GrpcNotificationServer(INotificationService notificationService)
    {
        this.notificationService = notificationService;
    }

    public override async Task<NotificationListResponse> GetNotifications(GetNotificationsRequest request,
        ServerCallContext context)
    {
        List<Model.Notification> notifications = await notificationService.GetNotificationsAsync(request.MemberId);

        NotificationListResponse response = new NotificationListResponse();
        foreach (Model.Notification notification in notifications)
        {
            response.Notifications.Add(MapToGrpc(notification));
        }
        response.UnreadCount = notifications.Count(n => !n.IsRead);
        return response;
    }

    public override async Task<MarkAllAsReadResponse> MarkAllAsRead(MarkAllAsReadRequest request,
        ServerCallContext context)
    {
        int marked = await notificationService.MarkAllAsReadAsync(request.MemberId);
        return new MarkAllAsReadResponse { Marked = marked };
    }

    private static Notification MapToGrpc(Model.Notification notification)
    {
        return new Notification
        {
            Id = notification.Id,
            MemberId = notification.MemberId,
            Type = notification.Type,
            Title = notification.Title,
            Message = notification.Message,
            CreatedAt = notification.CreatedAt.ToString("yyyy-MM-ddTHH:mm:ss", CultureInfo.InvariantCulture),
            Read = notification.IsRead
        };
    }
}
