package dk.via.sep3.bookingservice.repository;

import dk.via.sep3.bookingservice.model.Booking;
import dk.via.sep3.bookingservice.model.CheckIn;
import org.springframework.data.jpa.repository.JpaRepository;

// check-ins (table check_in)
public interface CheckInRepository extends JpaRepository<CheckIn, Integer> {

  // the check-in of a booking (null if the member has not checked in)
  CheckIn findByBooking(Booking booking);
}
