package dk.via.sep3.workoutservice.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class WorkoutPlanRequest {
  public static final String NEW = "NEW";
  public static final String PLAN_READY = "PLAN_READY";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer requestId;
  @Column(nullable = false)
  private Integer memberId;                              // a member in the Booking Service (no foreign key)
  @Column(nullable = false)
  private Integer trainerId;                             // a trainer in the Booking Service (no foreign key)
  @Column(nullable = false)
  private String goal;
  @Column(nullable = false)
  private String experienceLevel;
  private int daysPerWeek;
  @Column(length = 1000)
  private String limitations;
  @Column(length = 1000)
  private String notes;
  @Column(nullable = false)
  private String status;                                 // NEW or PLAN_READY
  @Column(nullable = false)
  private LocalDateTime requestedAt;
  private LocalDateTime finishedAt;                      // set once, when the trainer finishes the plan

  public WorkoutPlanRequest() {
  }

  public WorkoutPlanRequest(Integer requestId, Integer memberId, Integer trainerId, String goal,
      String experienceLevel, int daysPerWeek, String limitations, String notes, String status,
      LocalDateTime requestedAt, LocalDateTime finishedAt) {
    this.requestId = requestId;
    this.memberId = memberId;
    this.trainerId = trainerId;
    this.goal = goal;
    this.experienceLevel = experienceLevel;
    this.daysPerWeek = daysPerWeek;
    this.limitations = limitations;
    this.notes = notes;
    this.status = status;
    this.requestedAt = requestedAt;
    this.finishedAt = finishedAt;
  }

  public Integer getRequestId() { return requestId; }
  public void setRequestId(Integer requestId) { this.requestId = requestId; }

  public Integer getMemberId() { return memberId; }
  public void setMemberId(Integer memberId) { this.memberId = memberId; }

  public Integer getTrainerId() { return trainerId; }
  public void setTrainerId(Integer trainerId) { this.trainerId = trainerId; }

  public String getGoal() { return goal; }
  public void setGoal(String goal) { this.goal = goal; }

  public String getExperienceLevel() { return experienceLevel; }
  public void setExperienceLevel(String experienceLevel) { this.experienceLevel = experienceLevel; }

  public int getDaysPerWeek() { return daysPerWeek; }
  public void setDaysPerWeek(int daysPerWeek) { this.daysPerWeek = daysPerWeek; }

  public String getLimitations() { return limitations; }
  public void setLimitations(String limitations) { this.limitations = limitations; }

  public String getNotes() { return notes; }
  public void setNotes(String notes) { this.notes = notes; }

  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }

  public LocalDateTime getRequestedAt() { return requestedAt; }
  public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }

  public LocalDateTime getFinishedAt() { return finishedAt; }
  public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }

  @Override
  public String toString() {
    return "WorkoutPlanRequest{" +
        "requestId=" + requestId +
        ", memberId=" + memberId +
        ", trainerId=" + trainerId +
        ", goal='" + goal + '\'' +
        ", status='" + status + '\'' +
        ", requestedAt=" + requestedAt +
        ", finishedAt=" + finishedAt +
        '}';
  }
}
