package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.ClassTypeStatisticsDTO;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.bookingservice.model.Booking;
import dk.via.sep3.bookingservice.model.CheckIn;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// White-box tests of StatisticsServiceImpl. Classes in the past can not be booked, so their bookings and
// check-ins are saved directly in the database.
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class StatisticsServiceImplTest extends ServiceTestBase {

  // ---------- Zero ----------

  @Test
  @Order(1)
  void periodWithoutEndedClassesHasNoStatistics() {
    newClass(day.atTime(10, 0), 4);                              // has not taken place yet

    assertThat(statisticsService.getStatistics(LocalDate.now().minusDays(7), day)).isEmpty();
  }

  // ---------- Many ----------

  @Test
  @Order(20)
  void onlyEndedClassesAreCountedWithBookingsCheckInsAndAge() {
    int emma = newMember("Emma Larsen");                         // both members are born on 1 January 2000
    int lars = newMember("Lars Hansen");
    LocalDate lastWeek = LocalDate.now().minusDays(7);
    int pastClass = newClass(lastWeek.atTime(10, 0), 4);
    newClass(day.atTime(10, 0), 4);                              // has not taken place yet: not counted
    Booking emmaBooking = saveBooking(emma, pastClass, lastWeek.atTime(8, 0));
    saveBooking(lars, pastClass, lastWeek.atTime(8, 5));
    checkInRepository.save(new CheckIn(null, emmaBooking, lastWeek.atTime(9, 55)));

    List<ClassTypeStatisticsDTO> statistics = statisticsService.getStatistics(lastWeek.minusDays(1), day);

    assertThat(statistics).hasSize(1);
    ClassTypeStatisticsDTO yogaStatistics = statistics.get(0);
    assertThat(yogaStatistics.classes()).isEqualTo(1);
    assertThat(yogaStatistics.bookings()).isEqualTo(2);
    assertThat(yogaStatistics.checkIns()).isEqualTo(1);
    assertThat(yogaStatistics.attendanceRate()).isEqualTo(50);       // 1 of 2 checked in
    assertThat(yogaStatistics.averageFullPercent()).isEqualTo(50);   // 2 of 4 places
    assertThat(yogaStatistics.averageAge()).isEqualTo(Period.between(LocalDate.of(2000, 1, 1), lastWeek).getYears());
  }

  // ---------- Exception ----------

  @Test
  @Order(40)
  void periodThatEndsBeforeItStartsIsRefused() {
    assertThatThrownBy(() -> statisticsService.getStatistics(day, day.minusDays(1)))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("Choose a period: a from date and a to date that is not before it.");
  }
}
