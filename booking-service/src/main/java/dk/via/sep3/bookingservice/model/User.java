package dk.via.sep3.bookingservice.model;

import jakarta.persistence.*;

@Entity
@Table(name = "app_user")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "role")                      // MEMBER, TRAINER or ADMIN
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
  private String passwordHash;                           // made by PasswordHasher
  private boolean isActive;

  public User() {
  }

  public User(Integer userId, String name, String email, String phone, String password, boolean isActive) {
    this.userId = userId;
    this.name = name;
    this.email = email;
    this.phone = phone;
    this.passwordHash = password;
    this.isActive = isActive;
  }

  // MEMBER, TRAINER or ADMIN
  public abstract String getRole();

  public Integer getUserId() { return userId; }
  public void setUserId(Integer userId) { this.userId = userId; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public String getEmail() { return email; }
  public void setEmail(String email) { this.email = email; }

  public String getPhone() { return phone; }
  public void setPhone(String phone) { this.phone = phone; }

  public String getPasswordHash() { return passwordHash; }
  public void setPasswordHash(String password) { this.passwordHash = password; }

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
