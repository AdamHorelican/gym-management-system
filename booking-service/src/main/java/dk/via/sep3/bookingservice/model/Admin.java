package dk.via.sep3.bookingservice.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("ADMIN")
public class Admin extends User {

  public Admin() {
  }

  public Admin(Integer userId, String name, String email, String phone, String password, boolean isActive) {
    super(userId, name, email, phone, password, isActive);
  }

  @Override
  public String getRole() { return "ADMIN"; }
}
