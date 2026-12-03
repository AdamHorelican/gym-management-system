namespace GymNotification.Dto;

// the JSON message the Booking and Workout services send through RabbitMQ
// it has the same fields as the Java record dk.via.sep3.bookingservice.dto.NotificationEvent
public record NotificationEvent(
    string Type,
    int MemberId,
    string MemberName,
    string MemberEmail,
    string Title,
    string Message,
    DateTime CreatedAt);
