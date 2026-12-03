package dk.via.sep3.bookingservice.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

// Entity class for Admin: an employee who runs the system
@Entity
@DiscriminatorValue("ADMIN")
public class Admin extends User {

  // NoArg Constructor
  public Admin() {
  }

  // AllArgs Constructor
  public Admin(Integer userId, String name, String email, String phone, String password, boolean isActive) {
    super(userId, name, email, phone, password, isActive);
  }

  @Override
  public String getRole() { return "ADMIN"; }
}
