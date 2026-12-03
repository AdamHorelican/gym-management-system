namespace GymNotification.Service;

// sends emails (to Mailpit while we develop and test)
public interface IEmailSender
{
    Task SendAsync(string toEmail, string toName, string subject, string body);
}
