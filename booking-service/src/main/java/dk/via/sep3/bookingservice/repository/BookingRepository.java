package dk.via.sep3.bookingservice.repository;

import dk.via.sep3.bookingservice.model.Booking;
import dk.via.sep3.bookingservice.model.FitnessClass;
import dk.via.sep3.bookingservice.model.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Integer> {

  // the booking of one member for one class (null if there is none)
  Booking findByFitnessClassAndMember(FitnessClass fitnessClass, Member member);

  // the bookings of one class, first booked first
  List<Booking> findByFitnessClassOrderByBookedAtAsc(FitnessClass fitnessClass);

  // SELECT count(*) FROM booking WHERE class_id = ?
  long countByFitnessClass(FitnessClass fitnessClass);

  // the bookings of one member, in the order of the classes
  @Query("select b from Booking b where b.member = :member order by b.fitnessClass.date, b.fitnessClass.startTime")
  List<Booking> findBookingsOfMember(@Param("member") Member member);

  // how many classes a member has booked in one week (Monday to Sunday). cancelled classes do not count
  @Query("select count(b) from Booking b where b.member = :member and b.fitnessClass.status = 'SCHEDULED'"
      + " and b.fitnessClass.date between :monday and :sunday")
  long countBookingsInWeek(@Param("member") Member member, @Param("monday") LocalDate monday,
      @Param("sunday") LocalDate sunday);

  // the bookings of the classes between two dates with their class and member
  @Query("select b from Booking b join fetch b.fitnessClass c join fetch b.member where c.date between :from and :to")
  List<Booking> findBookingsBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
