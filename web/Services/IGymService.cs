using GymWeb.Models;

namespace GymWeb.Services;

public interface IGymService
{
    List<GymClass> GetClasses(DateTime from, DateTime to);
    List<GymClass> GetAllClasses();
    List<GymClass> GetClassesByTrainer(int trainerId);
    GymClass? GetClass(int id);
    string? SaveClass(GymClass c);
    void CancelClass(int id);

    List<ClassType> GetClassTypes();
    void SaveClassType(ClassType t);

    MemberStatus StatusFor(AppUser member, GymClass c);
    int WaitingPosition(int memberId, GymClass c);
    int ClassesUsed(int memberId, DateTime weekStart);
    string? Book(AppUser member, int classId);
    string? CancelBooking(int memberId, int classId);
    string? JoinWaiting(AppUser member, int classId);
    void LeaveWaiting(int memberId, int classId);
    string? CheckIn(int memberId, int classId);
    List<GymClass> BookingsFor(int memberId);
    List<GymClass> WaitingFor(int memberId);

    List<AppNotification> GetNotifications(int memberId);
    int UnreadCount(int memberId);
    void MarkAllRead(int memberId);

    string? AddRequest(PlanRequest r, List<AppUser> trainers);
    List<PlanRequest> GetRequestsForTrainer(int trainerId);
    WorkoutPlan? NewPlanFromRequest(int requestId, AppUser trainer);
    WorkoutPlan? GetPlanForRequest(int requestId);
    List<WorkoutPlan> GetPlans();
    WorkoutPlan? GetPlan(int id);
    WorkoutPlan? GetPlanForMember(int memberId);
    void SavePlan(WorkoutPlan p);

    List<ClassStat> GetStats();
}
