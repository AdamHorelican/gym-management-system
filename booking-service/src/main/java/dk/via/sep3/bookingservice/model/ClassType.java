package dk.via.sep3.bookingservice.model;

import jakarta.persistence.*;

@Entity
public class ClassType {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer classTypeId;
  @Column(nullable = false, unique = true)
  private String name;
  @Column(length = 1000)
  private String description;
  private boolean isActive;

  public ClassType() {
  }

  public ClassType(Integer classTypeId, String name, String description, boolean isActive) {
    this.classTypeId = classTypeId;
    this.name = name;
    this.description = description;
    this.isActive = isActive;
  }

  public Integer getClassTypeId() { return classTypeId; }
  public void setClassTypeId(Integer classTypeId) { this.classTypeId = classTypeId; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }

  public boolean isActive() { return isActive; }
  public void setActive(boolean active) { isActive = active; }

  @Override
  public String toString() {
    return "ClassType{" +
        "classTypeId=" + classTypeId +
        ", name='" + name + '\'' +
        ", isActive=" + isActive +
        '}';
  }
}
