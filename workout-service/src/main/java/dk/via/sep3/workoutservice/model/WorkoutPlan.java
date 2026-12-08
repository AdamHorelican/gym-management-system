package dk.via.sep3.workoutservice.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class WorkoutPlan {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer planId;
  @Column(nullable = false, unique = true)               // one plan per member, a new plan replaces the old one
  private Integer memberId;
  @Column(nullable = false)
  private Integer trainerId;
  @Column(nullable = false)
  private String title;
  private String goal;
  @Column(length = 2000)
  private String notes;
  @Column(nullable = false)
  private LocalDateTime updatedAt;
  @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("exerciseId")
  private List<Exercise> exercises = new ArrayList<>();

  public WorkoutPlan() {
  }

  public WorkoutPlan(Integer planId, Integer memberId, Integer trainerId, String title, String goal, String notes,
      LocalDateTime updatedAt) {
    this.planId = planId;
    this.memberId = memberId;
    this.trainerId = trainerId;
    this.title = title;
    this.goal = goal;
    this.notes = notes;
    this.updatedAt = updatedAt;
  }

  public void replaceExercises(List<Exercise> newExercises) {
    exercises.clear();
    for (Exercise exercise : newExercises) {
      exercise.setPlan(this);
      exercises.add(exercise);
    }
  }

  public Integer getPlanId() { return planId; }
  public void setPlanId(Integer planId) { this.planId = planId; }

  public Integer getMemberId() { return memberId; }
  public void setMemberId(Integer memberId) { this.memberId = memberId; }

  public Integer getTrainerId() { return trainerId; }
  public void setTrainerId(Integer trainerId) { this.trainerId = trainerId; }

  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }

  public String getGoal() { return goal; }
  public void setGoal(String goal) { this.goal = goal; }

  public String getNotes() { return notes; }
  public void setNotes(String notes) { this.notes = notes; }

  public LocalDateTime getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

  public List<Exercise> getExercises() { return exercises; }
  public void setExercises(List<Exercise> exercises) { this.exercises = exercises; }

  @Override
  public String toString() {
    return "WorkoutPlan{" +
        "planId=" + planId +
        ", memberId=" + memberId +
        ", trainerId=" + trainerId +
        ", title='" + title + '\'' +
        ", exercises=" + exercises.size() +
        ", updatedAt=" + updatedAt +
        '}';
  }
}
