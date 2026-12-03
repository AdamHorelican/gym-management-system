package dk.via.sep3.bookingservice.repository;

import dk.via.sep3.bookingservice.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// members, trainers and admins (table app_user); findAll(), save(), findById()... are already included
public interface UserRepository extends JpaRepository<User, Integer> {

  // SELECT * FROM app_user WHERE email = ?  (null if nobody has that email)
  User findByEmail(String email);

  // SELECT ... FOR UPDATE: locks the user's row until the transaction ends
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select u from User u where u.userId = :id")
  User findByIdForUpdate(@Param("id") Integer id);
}
