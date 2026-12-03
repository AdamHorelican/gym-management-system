package dk.via.sep3.bookingservice.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;

// Entity class for FitnessClass: one class in the class room, for example Yoga on Monday 17:00-18:00
@Entity
public class FitnessClass {
  public static final String SCHEDULED = "SCHEDULED";
  public static final String CANCELLED = "CANCELLED";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer classId;
  @ManyToOne
  @JoinColumn(name = "class_type_id", nullable = false)
  private ClassType classType;
  @ManyToOne
  @JoinColumn(name = "trainer_id", nullable = false)
  private Trainer trainer;
  @Column(nullable = false)
  private LocalDate date;
  @Column(nullable = false)
  private LocalTime startTime;
  @Column(nullable = false)
  private LocalTime endTime;
  private int capacity;                                  // 1 to 15
  @Column(nullable = false)
  private String status;                                 // SCHEDULED or CANCELLED

  // NoArg Constructor
  public FitnessClass() {
  }

  // AllArgs Constructor
  public FitnessClass(Integer classId, ClassType classType, Trainer trainer, LocalDate date, LocalTime startTime,
      LocalTime endTime, int capacity, String status) {
    this.classId = classId;
    this.classType = classType;
    this.trainer = trainer;
    this.date = date;
    this.startTime = startTime;
    this.endTime = endTime;
    this.capacity = capacity;
    this.status = status;
  }

  public Integer getClassId() { return classId; }
  public void setClassId(Integer classId) { this.classId = classId; }

  public ClassType getClassType() { return classType; }
  public void setClassType(ClassType classType) { this.classType = classType; }

  public Trainer getTrainer() { return trainer; }
  public void setTrainer(Trainer trainer) { this.trainer = trainer; }

  public LocalDate getDate() { return date; }
  public void setDate(LocalDate date) { this.date = date; }

  public LocalTime getStartTime() { return startTime; }
  public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

  public LocalTime getEndTime() { return endTime; }
  public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

  public int getCapacity() { return capacity; }
  public void setCapacity(int capacity) { this.capacity = capacity; }

  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }

  @Override
  public String toString() {
    return "FitnessClass{" +
        "classId=" + classId +
        ", classType=" + (classType == null ? null : classType.getName()) +
        ", trainerId=" + (trainer == null ? null : trainer.getUserId()) +
        ", date=" + date +
        ", startTime=" + startTime +
        ", endTime=" + endTime +
        ", capacity=" + capacity +
        ", status='" + status + '\'' +
        '}';
  }
}
