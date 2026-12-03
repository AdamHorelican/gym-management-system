package dk.via.sep3.bookingservice.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

// Entity class for Trainer: an employee who runs classes
@Entity
@DiscriminatorValue("TRAINER")
public class Trainer extends User {

  // NoArg Constructor
  public Trainer() {
  }

  // AllArgs Constructor
  public Trainer(Integer userId, String name, String email, String phone, String password, boolean isActive) {
    super(userId, name, email, phone, password, isActive);
  }

  @Override
  public String getRole() { return "TRAINER"; }
}
