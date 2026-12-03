using GymNotification.Dto;
using GymNotification.Model;
using GymNotification.Repository;

namespace GymNotification.Service;

public class NotificationServiceImpl : INotificationService
{
    private readonly INotificationRepository notificationRepository;
    private readonly IEmailSender emailSender;
    private readonly ILogger<NotificationServiceImpl> log;

    public NotificationServiceImpl(INotificationRepository notificationRepository, IEmailSender emailSender,
        ILogger<NotificationServiceImpl> log)
    {
        this.notificationRepository = notificationRepository;
        this.emailSender = emailSender;
        this.log = log;
    }

    // an event came from RabbitMQ: save it for the app, then send the email
    public async Task HandleEventAsync(NotificationEvent notificationEvent)
    {
        Notification notification = new Notification(notificationEvent.MemberId, notificationEvent.Type,
            notificationEvent.Title, notificationEvent.Message, notificationEvent.CreatedAt);
        await notificationRepository.AddAsync(notification);
        log.LogInformation("Saved {Notification}", notification);

        try
        {
            await emailSender.SendAsync(notificationEvent.MemberEmail, notificationEvent.MemberName,
                notificationEvent.Title, notificationEvent.Message);
            log.LogInformation("Sent email to {Email}", notificationEvent.MemberEmail);
        }
        catch (Exception e)
        {
            // the notification is already saved in the app, so a failed email does not stop it
            log.LogWarning("Could not send email to {Email}: {Error}", notificationEvent.MemberEmail, e.Message);
        }
    }

    // the member's notifications, newest first
    public async Task<List<Notification>> GetNotificationsAsync(int memberId)
    {
        return await notificationRepository.GetByMemberAsync(memberId);
    }

    // "Mark all as read" on the website
    public async Task<int> MarkAllAsReadAsync(int memberId)
    {
        return await notificationRepository.MarkAllAsReadAsync(memberId);
    }
}
