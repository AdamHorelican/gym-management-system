package dk.via.sep3.bookingservice.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;

// Entity class for Member: a user who has paid for a membership and books classes
@Entity
@DiscriminatorValue("MEMBER")
public class Member extends User {
  private LocalDate dateOfBirth;                         // can be empty; used for the average age statistic

  // NoArg Constructor
  public Member() {
  }

  // AllArgs Constructor
  public Member(Integer userId, String name, String email, String phone, String password, boolean isActive,
      LocalDate dateOfBirth) {
    super(userId, name, email, phone, password, isActive);
    this.dateOfBirth = dateOfBirth;
  }

  @Override
  public String getRole() { return "MEMBER"; }

  public LocalDate getDateOfBirth() { return dateOfBirth; }
  public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
}
