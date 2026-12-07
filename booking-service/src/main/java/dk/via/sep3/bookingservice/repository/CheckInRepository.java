package dk.via.sep3.bookingservice.repository;

import dk.via.sep3.bookingservice.model.Booking;
import dk.via.sep3.bookingservice.model.CheckIn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface CheckInRepository extends JpaRepository<CheckIn, Integer> {

  // the check-in of a booking (null if the member has not checked in)
  CheckIn findByBooking(Booking booking);

  // the ids of the bookings that were checked in, for the classes between two dates, in one query (statistics)
  @Query("select b.bookingId from CheckIn ci join ci.booking b join b.fitnessClass c where c.date between :from and :to")
  List<Integer> findCheckedInBookingIdsBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
