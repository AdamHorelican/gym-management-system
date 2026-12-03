namespace GymNotification.Model;

// one in-app notification for a member (a row in the Notification DB)
public class Notification
{
    public int Id { get; set; }
    public int MemberId { get; set; }
    public string Type { get; set; } = "";       // BOOKING_CONFIRMED, MOVED_FROM_WAITING_LIST, CLASS_CANCELLED or PLAN_READY
    public string Title { get; set; } = "";
    public string Message { get; set; } = "";
    public DateTime CreatedAt { get; set; }
    public bool IsRead { get; set; }

    public Notification()
    {
    }

    public Notification(int memberId, string type, string title, string message, DateTime createdAt)
    {
        MemberId = memberId;
        Type = type;
        Title = title;
        Message = message;
        CreatedAt = createdAt;
        IsRead = false;
    }

    public override string ToString()
    {
        return $"Notification{{Id={Id}, MemberId={MemberId}, Type={Type}, Title={Title}, IsRead={IsRead}}}";
    }
}
