package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.BookingDTO;
import dk.via.sep3.bookingservice.dto.NotificationEvent;
import dk.via.sep3.bookingservice.dto.ParticipantsDTO;
import dk.via.sep3.bookingservice.dto.WaitingListEntryDTO;
import dk.via.sep3.bookingservice.exception.NotFoundException;
import dk.via.sep3.bookingservice.exception.RuleViolationException;
import dk.via.sep3.bookingservice.model.WaitingListEntry;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

// White-box tests of BookingServiceImpl: booking, cancelling, the waiting list and check-in.
// The tests are ordered with ZOMB+E: Zero, One, Many, Boundary, Exception.
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BookingServiceImplTest extends ServiceTestBase {

  // ---------- Zero ----------

  @Test
  @Order(1)
  void memberWithoutBookingsHasEmptyLists() {
    int lars = newMember("Lars Hansen");

    assertThat(bookingService.getBookingsForMember(lars)).isEmpty();
    assertThat(bookingService.getWaitingListForMember(lars)).isEmpty();
  }

  @Test
  @Order(2)
  void newClassHasAllPlacesFree() {
    int yogaClass = newClass(day.atTime(10, 0), 10);

    ParticipantsDTO participants = bookingService.getParticipants(yogaClass);

    assertThat(participants.bookings()).isEmpty();
    assertThat(participants.waitingList()).isEmpty();
    assertThat(fitnessClassService.getClassById(yogaClass).freePlaces()).isEqualTo(10);
  }

  // ---------- One ----------

  @Test
  @Order(10)
  void bookingWorksWhenThereIsAFreePlace() {
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 10);

    BookingDTO booking = bookingService.bookClass(lars, yogaClass);

    assertThat(booking.memberId()).isEqualTo(lars);
    assertThat(booking.classTypeName()).isEqualTo("Yoga");
    assertThat(fitnessClassService.getClassById(yogaClass).freePlaces()).isEqualTo(9);
    // the confirmation goes to RabbitMQ, with the email address for the Notification Service
    ArgumentCaptor<NotificationEvent> event = ArgumentCaptor.forClass(NotificationEvent.class);
    verify(rabbitTemplate).convertAndSend(eq("gym.events"), eq("booking.confirmed"), event.capture());
    assertThat(event.getValue().type()).isEqualTo("BOOKING_CONFIRMED");
    assertThat(event.getValue().title()).isEqualTo("Booking confirmed: Yoga");
    assertThat(event.getValue().memberEmail()).isEqualTo("lars.hansen@example.com");
  }

  @Test
  @Order(11)
  void cancelRemovesTheBooking() {
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 10);
    bookingService.bookClass(lars, yogaClass);

    bookingService.cancelBooking(lars, yogaClass);

    assertThat(bookingService.getBookingsForMember(lars)).isEmpty();
    assertThat(fitnessClassService.getClassById(yogaClass).freePlaces()).isEqualTo(10);
  }

  @Test
  @Order(12)
  void checkInWorksInsideTheWindow() {
    skipNearMidnight();
    int lars = newMember("Lars Hansen");
    int soon = newClass(inMinutes(10), 10);                    // check-in opened 5 minutes ago
    bookingService.bookClass(lars, soon);

    assertThat(bookingService.checkIn(lars, soon).checkedIn()).isTrue();
  }

  // ---------- Many ----------

  @Test
  @Order(20)
  void waitingListPositionsCountUpAndMoveUp() {
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int ida = newMember("Ida Poulsen");
    int sofie = newMember("Sofie Holm");
    int yogaClass = newClass(day.atTime(10, 0), 1);
    bookingService.bookClass(emma, yogaClass);

    assertThat(bookingService.joinWaitingList(lars, yogaClass).position()).isEqualTo(1);
    assertThat(bookingService.joinWaitingList(ida, yogaClass).position()).isEqualTo(2);
    assertThat(bookingService.joinWaitingList(sofie, yogaClass).position()).isEqualTo(3);

    bookingService.leaveWaitingList(lars, yogaClass);           // the members behind move up
    assertThat(bookingService.getWaitingListForMember(ida).get(0).position()).isEqualTo(1);
    assertThat(bookingService.getWaitingListForMember(sofie).get(0).position()).isEqualTo(2);
  }

  @Test
  @Order(21)
  void cancelMovesTheFirstWaitingMemberIntoTheClass() {
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int ida = newMember("Ida Poulsen");
    int yogaClass = newClass(day.atTime(10, 0), 1);
    bookingService.bookClass(emma, yogaClass);
    bookingService.joinWaitingList(lars, yogaClass);
    bookingService.joinWaitingList(ida, yogaClass);

    bookingService.cancelBooking(emma, yogaClass);

    ParticipantsDTO participants = bookingService.getParticipants(yogaClass);
    assertThat(participants.bookings()).extracting(BookingDTO::memberId).containsExactly(lars);
    assertThat(participants.waitingList()).extracting(WaitingListEntryDTO::memberId).containsExactly(ida);
    assertThat(participants.waitingList().get(0).position()).isEqualTo(1);
    verify(rabbitTemplate).convertAndSend(eq("gym.events"), eq("booking.moved-from-waiting-list"),
        any(NotificationEvent.class));
  }

  @Test
  @Order(22)
  void waitingMemberAtTheWeeklyLimitIsSkipped() {
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int ida = newMember("Ida Poulsen");
    int fullClass = newClass(day.atTime(10, 0), 1);
    int other1 = newClass(day.atTime(12, 0), 10);
    int other2 = newClass(day.atTime(14, 0), 10);
    bookingService.bookClass(emma, fullClass);
    bookingService.joinWaitingList(lars, fullClass);
    bookingService.joinWaitingList(ida, fullClass);
    bookingService.bookClass(lars, other1);
    bookingService.bookClass(lars, other2);                     // Lars has now used both classes that week

    bookingService.cancelBooking(emma, fullClass);

    ParticipantsDTO participants = bookingService.getParticipants(fullClass);
    assertThat(participants.bookings()).extracting(BookingDTO::memberId).containsExactly(ida);
    assertThat(participants.waitingList()).extracting(WaitingListEntryDTO::memberId).containsExactly(lars);
  }

  @Test
  @Order(23)
  void fiveMembersBookingTheLastPlaceAtOnceGiveOneBooking() throws Exception {
    int lastPlace = newClass(day.atTime(10, 0), 1);
    List<Integer> members = new ArrayList<>();
    for (int i = 1; i <= 5; i++) {
      members.add(newMember("Member " + i));
    }

    // all five press "Book" at the same moment (NFR 3)
    ExecutorService pool = Executors.newFixedThreadPool(members.size());
    CountDownLatch start = new CountDownLatch(1);
    List<Future<Boolean>> results = new ArrayList<>();
    for (int memberId : members) {
      results.add(pool.submit(() -> tryToBook(start, memberId, lastPlace)));
    }
    start.countDown();
    int booked = 0;
    for (Future<Boolean> result : results) {
      booked += result.get() ? 1 : 0;
    }
    pool.shutdown();

    assertThat(booked).isEqualTo(1);
    assertThat(fitnessClassService.getClassById(lastPlace).booked()).isEqualTo(1);
  }

  // ---------- Boundary ----------

  @Test
  @Order(30)
  void lastFreePlaceCanBeBookedThenTheClassIsFull() {
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 1);

    assertThat(bookingService.bookClass(emma, yogaClass)).isNotNull();
    assertThatThrownBy(() -> bookingService.bookClass(lars, yogaClass))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("The class is full. You can join the waiting list.");
  }

  @Test
  @Order(31)
  void thirdBookingInAWeekFailsAndTheNextWeekWorks() {
    int lars = newMember("Lars Hansen");
    int first = newClass(day.atTime(8, 0), 10);
    int second = newClass(day.atTime(10, 0), 10);              // two on the same day is fine
    int third = newClass(day.atTime(12, 0), 10);
    int nextWeek = newClass(day.plusWeeks(1).atTime(10, 0), 10);
    bookingService.bookClass(lars, first);
    bookingService.bookClass(lars, second);

    assertThatThrownBy(() -> bookingService.bookClass(lars, third))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("You have already booked 2 classes in that week (Monday to Sunday).");
    assertThat(bookingService.bookClass(lars, nextWeek)).isNotNull();
  }

  @Test
  @Order(32)
  void cancelledBookingGivesThePlaceInTheWeekBack() {
    int lars = newMember("Lars Hansen");
    int first = newClass(day.atTime(8, 0), 10);
    int second = newClass(day.atTime(10, 0), 10);
    int third = newClass(day.atTime(12, 0), 10);
    bookingService.bookClass(lars, first);
    bookingService.bookClass(lars, second);

    bookingService.cancelBooking(lars, first);

    assertThat(bookingService.bookClass(lars, third)).isNotNull();
  }

  @Test
  @Order(33)
  void classesCanBeBooked14DaysAheadButNot15() {
    int lars = newMember("Lars Hansen");
    int emma = newMember("Emma Larsen");
    int in14Days = newClass(LocalDate.now().plusDays(14).atTime(10, 0), 10);
    int in15Days = newClass(LocalDate.now().plusDays(15).atTime(10, 0), 10);

    assertThat(bookingService.bookClass(lars, in14Days)).isNotNull();
    assertThatThrownBy(() -> bookingService.bookClass(emma, in15Days))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("Classes can be booked up to 14 days ahead.");
  }

  @Test
  @Order(34)
  void membershipEndingTodayCanStillBook() {
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 10);
    setMembershipEnd(lars, LocalDate.now());

    assertThat(bookingService.bookClass(lars, yogaClass)).isNotNull();
  }

  @Test
  @Order(35)
  void waitingListIsOpenMoreThanTwoHoursBeforeAndClosedLater() {
    skipNearMidnight();
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int inThreeDays = newClass(day.atTime(10, 0), 1);
    int inOneHour = newClass(inMinutes(60), 1);
    bookingService.bookClass(emma, inThreeDays);
    bookingService.bookClass(emma, inOneHour);                  // booking is possible until the class starts

    assertThat(bookingService.joinWaitingList(lars, inThreeDays).position()).isEqualTo(1);
    assertThatThrownBy(() -> bookingService.joinWaitingList(lars, inOneHour))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("The waiting list closes 2 hours before the class starts.");
  }

  @Test
  @Order(36)
  void placeFreedLessThanTwoHoursBeforeIsNotGivenToTheWaitingList() {
    skipNearMidnight();
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int soon = newClass(inMinutes(60), 1);
    bookingService.bookClass(emma, soon);
    // Lars joined the waiting list earlier, before it closed
    waitingListEntryRepository.save(new WaitingListEntry(null, fitnessClassRepository.findById(soon).orElseThrow(),
        member(lars), LocalDateTime.now().minusHours(3)));

    bookingService.cancelBooking(emma, soon);

    assertThat(bookingService.getParticipants(soon).bookings()).isEmpty();     // nobody was moved in
    assertThat(fitnessClassService.getClassById(soon).freePlaces()).isEqualTo(1);
  }

  @Test
  @Order(37)
  void checkInOpens15MinutesBeforeAndClosesWhenTheClassEnds() {
    skipNearMidnight();
    int lars = newMember("Lars Hansen");
    int inOneHour = newClass(inMinutes(60), 10);
    int ended = newClass(inMinutes(-120), 10);                  // started 2 hours ago, ended 1 hour ago
    bookingService.bookClass(lars, inOneHour);
    saveBooking(lars, ended, LocalDateTime.now().minusDays(1));

    assertThatThrownBy(() -> bookingService.checkIn(lars, inOneHour))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("Check-in opens 15 minutes before the class starts.");
    assertThatThrownBy(() -> bookingService.checkIn(lars, ended))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("The class has already ended.");
  }

  // ---------- Exception ----------

  @Test
  @Order(40)
  void bookingFailsWhenTheMembershipHasEnded() {
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 10);
    setMembershipEnd(lars, LocalDate.now().minusDays(1));

    assertThatThrownBy(() -> bookingService.bookClass(lars, yogaClass))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("Your membership has ended. Extend it on the Membership page.");
  }

  @Test
  @Order(41)
  void bookingFailsWhenTheAccountIsDeactivated() {
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 10);
    userService.setUserActive(lars, false);

    assertThatThrownBy(() -> bookingService.bookClass(lars, yogaClass))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("This account is deactivated.");
  }

  @Test
  @Order(42)
  void bookingFailsWhenTheClassIsCancelled() {
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 10);
    fitnessClassService.cancelClass(yogaClass, anna.getUserId());

    assertThatThrownBy(() -> bookingService.bookClass(lars, yogaClass))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("This class is cancelled.");
  }

  @Test
  @Order(43)
  void bookingFailsWhenTheClassHasStarted() {
    skipNearMidnight();
    int lars = newMember("Lars Hansen");
    int started = newClass(inMinutes(-10), 10);

    assertThatThrownBy(() -> bookingService.bookClass(lars, started))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("This class has already started.");
  }

  @Test
  @Order(44)
  void bookingTheSameClassTwiceFails() {
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 10);
    bookingService.bookClass(lars, yogaClass);

    assertThatThrownBy(() -> bookingService.bookClass(lars, yogaClass))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("You have already booked this class.");
    // only the first booking sent a confirmation
    verify(rabbitTemplate).convertAndSend(eq("gym.events"), eq("booking.confirmed"), any(NotificationEvent.class));
  }

  @Test
  @Order(45)
  void bookingFailsWhenTheMemberIsOnTheWaitingList() {
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 1);
    bookingService.bookClass(emma, yogaClass);
    bookingService.joinWaitingList(lars, yogaClass);

    assertThatThrownBy(() -> bookingService.bookClass(lars, yogaClass))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("You are on the waiting list for this class.");
  }

  @Test
  @Order(46)
  void bookingAFullClassFailsWhenItsWaitingListHasClosed() {
    skipNearMidnight();
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int soon = newClass(inMinutes(60), 1);
    bookingService.bookClass(emma, soon);

    assertThatThrownBy(() -> bookingService.bookClass(lars, soon))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("The class is full and its waiting list has closed.");
  }

  @Test
  @Order(47)
  void cancelFailsAfterTheClassHasStarted() {
    skipNearMidnight();
    int lars = newMember("Lars Hansen");
    int started = newClass(inMinutes(-10), 10);
    saveBooking(lars, started, LocalDateTime.now().minusDays(1));

    assertThatThrownBy(() -> bookingService.cancelBooking(lars, started))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("The class has already started, so the booking can not be cancelled.");
  }

  @Test
  @Order(48)
  void cancelFailsWithoutABooking() {
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 10);

    assertThatThrownBy(() -> bookingService.cancelBooking(lars, yogaClass))
        .isInstanceOf(NotFoundException.class)
        .hasMessage("You have no booking for this class.");
  }

  @Test
  @Order(49)
  void joiningTheWaitingListFailsWhenThereAreFreePlaces() {
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 10);

    assertThatThrownBy(() -> bookingService.joinWaitingList(lars, yogaClass))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("The class still has free places, so you can book it.");
  }

  @Test
  @Order(50)
  void joiningTheWaitingListTwiceFails() {
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 1);
    bookingService.bookClass(emma, yogaClass);
    bookingService.joinWaitingList(lars, yogaClass);

    assertThatThrownBy(() -> bookingService.joinWaitingList(lars, yogaClass))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("You are already on the waiting list for this class.");
  }

  @Test
  @Order(51)
  void joiningTheWaitingListFailsAtTheWeeklyLimit() {
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int fullClass = newClass(day.atTime(10, 0), 1);
    bookingService.bookClass(emma, fullClass);
    bookingService.bookClass(lars, newClass(day.atTime(12, 0), 10));
    bookingService.bookClass(lars, newClass(day.atTime(14, 0), 10));

    assertThatThrownBy(() -> bookingService.joinWaitingList(lars, fullClass))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("You have already booked 2 classes in that week (Monday to Sunday).");
  }

  // true if the booking worked, false if the class was full
  private boolean tryToBook(CountDownLatch start, int memberId, int classId) throws InterruptedException {
    start.await();
    try {
      bookingService.bookClass(memberId, classId);
      return true;
    } catch (RuleViolationException e) {
      return false;
    }
  }
}
