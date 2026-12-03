package dk.via.sep3.bookingservice.config;

import dk.via.sep3.bookingservice.dto.CreateUserDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.bookingservice.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// nobody can register on their own, so the first admin account is created at startup (not in tests)
@Component
@Profile("!test")
public class FirstAdminRunner implements CommandLineRunner {
  private static final Logger log = LoggerFactory.getLogger(FirstAdminRunner.class);

  private final UserService userService;
  private final String adminEmail;
  private final String adminPassword;

  @Autowired
  public FirstAdminRunner(UserService userService, @Value("${admin.email}") String adminEmail,
      @Value("${admin.password}") String adminPassword) {
    this.userService = userService;
    this.adminEmail = adminEmail;
    this.adminPassword = adminPassword;
  }

  @Override
  public void run(String... args) {
    if (!userService.getAllUsers("ADMIN").isEmpty()) {
      return;                                 // there is an admin already
    }
    try {
      userService.addUser(new CreateUserDTO("ADMIN", "Admin", adminEmail, "", adminPassword, null, null));
      log.info("Created the first admin account: {}", adminEmail);
    } catch (GymException e) {
      log.warn("Could not create the first admin account: {}", e.getMessage());
    }
  }
}
