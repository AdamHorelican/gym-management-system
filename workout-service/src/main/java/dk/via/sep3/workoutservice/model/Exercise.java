package dk.via.sep3.workoutservice.model;

import jakarta.persistence.*;

@Entity
public class Exercise {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer exerciseId;
  @ManyToOne
  @JoinColumn(name = "plan_id", nullable = false)
  private WorkoutPlan plan;
  @Column(nullable = false)
  private String name;
  private int sets;
  private int repetitions;
  private Double weight;                                 // kg, can be empty (for example a plank)
  private Integer restPeriod;                            // seconds, can be empty
  private String notes;

  public Exercise() {
  }

  public Exercise(Integer exerciseId, WorkoutPlan plan, String name, int sets, int repetitions, Double weight,
      Integer restPeriod, String notes) {
    this.exerciseId = exerciseId;
    this.plan = plan;
    this.name = name;
    this.sets = sets;
    this.repetitions = repetitions;
    this.weight = weight;
    this.restPeriod = restPeriod;
    this.notes = notes;
  }

  public Integer getExerciseId() { return exerciseId; }
  public void setExerciseId(Integer exerciseId) { this.exerciseId = exerciseId; }

  public WorkoutPlan getPlan() { return plan; }
  public void setPlan(WorkoutPlan plan) { this.plan = plan; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public int getSets() { return sets; }
  public void setSets(int sets) { this.sets = sets; }

  public int getRepetitions() { return repetitions; }
  public void setRepetitions(int repetitions) { this.repetitions = repetitions; }

  public Double getWeight() { return weight; }
  public void setWeight(Double weight) { this.weight = weight; }

  public Integer getRestPeriod() { return restPeriod; }
  public void setRestPeriod(Integer restPeriod) { this.restPeriod = restPeriod; }

  public String getNotes() { return notes; }
  public void setNotes(String notes) { this.notes = notes; }

  @Override
  public String toString() {
    return "Exercise{" +
        "exerciseId=" + exerciseId +
        ", name='" + name + '\'' +
        ", sets=" + sets +
        ", repetitions=" + repetitions +
        ", weight=" + weight +
        ", restPeriod=" + restPeriod +
        '}';
  }
}
