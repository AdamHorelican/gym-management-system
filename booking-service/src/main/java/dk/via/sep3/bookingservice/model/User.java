package dk.via.sep3.bookingservice.model;

import jakarta.persistence.*;

// Entity class for User. Member, Trainer and Admin share one table, app_user (single-table inheritance)
@Entity
@Table(name = "app_user")                                // "user" is a reserved word in PostgreSQL
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "role")                      // MEMBER, TRAINER or ADMIN: which subclass the row is
public abstract class User {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer userId;
  @Column(nullable = false)
  private String name;
  @Column(nullable = false, unique = true)               // the login name
  private String email;
  @Column(nullable = false)
  private String phone;
  @Column(nullable = false)
  private String password;                               // plain text for now (school project), not hashed
  private boolean isActive;                              // false = deactivated, can not log in

  // NoArg Constructor (JPA needs it)
  public User() {
  }

  // AllArgs Constructor
  public User(Integer userId, String name, String email, String phone, String password, boolean isActive) {
    this.userId = userId;
    this.name = name;
    this.email = email;
    this.phone = phone;
    this.password = password;
    this.isActive = isActive;
  }

  // MEMBER, TRAINER or ADMIN (the value in the role column)
  public abstract String getRole();

  public Integer getUserId() { return userId; }
  public void setUserId(Integer userId) { this.userId = userId; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public String getEmail() { return email; }
  public void setEmail(String email) { this.email = email; }

  public String getPhone() { return phone; }
  public void setPhone(String phone) { this.phone = phone; }

  public String getPassword() { return password; }
  public void setPassword(String password) { this.password = password; }

  public boolean isActive() { return isActive; }
  public void setActive(boolean active) { isActive = active; }

  @Override
  public String toString() {
    return getRole() + "{" +
        "userId=" + userId +
        ", name='" + name + '\'' +
        ", email='" + email + '\'' +
        ", isActive=" + isActive +
        '}';
  }
}
