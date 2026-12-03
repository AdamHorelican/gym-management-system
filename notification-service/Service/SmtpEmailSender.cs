using System.Net.Mail;

namespace GymNotification.Service;

// sends the email with SMTP; the host and port come from appsettings.json (Mailpit: localhost:1025)
public class SmtpEmailSender : IEmailSender
{
    private readonly string host;
    private readonly int port;
    private readonly string from;

    public SmtpEmailSender(IConfiguration configuration)
    {
        host = configuration["Smtp:Host"] ?? "localhost";
        port = int.Parse(configuration["Smtp:Port"] ?? "1025");
        from = configuration["Smtp:From"] ?? "gym@example.com";
    }

    public async Task SendAsync(string toEmail, string toName, string subject, string body)
    {
        using MailMessage mail = new MailMessage(new MailAddress(from, "Gym"), new MailAddress(toEmail, toName));
        mail.Subject = subject;
        mail.Body = "Hi " + toName + ",\n\n" + body + "\n\nYour gym";

        using SmtpClient client = new SmtpClient(host, port);   // Mailpit needs no login and no SSL
        await client.SendMailAsync(mail);
    }
}
