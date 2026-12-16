package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.BookingDTO;
import dk.via.sep3.bookingservice.dto.FitnessClassDTO;
import dk.via.sep3.bookingservice.dto.NotificationEvent;
import dk.via.sep3.bookingservice.dto.SaveFitnessClassDTO;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.bookingservice.exception.NotAllowedException;
import dk.via.sep3.bookingservice.exception.RuleViolationException;
import dk.via.sep3.bookingservice.model.FitnessClass;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

// White-box tests of FitnessClassServiceImpl: scheduling, editing and cancelling classes.
// The tests are ordered with ZOMB+E: Zero, One, Many, Boundary, Exception.
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FitnessClassServiceImplTest extends ServiceTestBase {

  // ---------- Zero ----------

  @Test
  @Order(1)
  void periodWithoutClassesGivesAnEmptyList() {
    assertThat(fitnessClassService.getClasses(day, day.plusDays(6))).isEmpty();
  }

  // ---------- One ----------

  @Test
  @Order(10)
  void adminSchedulesAClassForTheChosenTrainer() {
    int admin = newAdmin();

    FitnessClassDTO created = fitnessClassService.addClass(saveClass(admin, day, 10, 12));

    assertThat(created.trainerId()).isEqualTo(anna.getUserId());
    assertThat(created.status()).isEqualTo(FitnessClass.SCHEDULED);
    assertThat(created.booked()).isZero();
    assertThat(created.freePlaces()).isEqualTo(12);
  }

  @Test
  @Order(11)
  void trainerIsAlwaysTheTrainerOfTheClassesTheySchedule() {
    int mikkel = newTrainer("Mikkel Holm");

    // Mikkel names Anna as the trainer, but a trainer can only schedule their own classes
    FitnessClassDTO created = fitnessClassService.addClass(saveClass(mikkel, day, 10, 12));

    assertThat(created.trainerId()).isEqualTo(mikkel);
  }

  // ---------- Many ----------

  @Test
  @Order(20)
  void classesOfAPeriodAreListedInTimeOrder() {
    int admin = newAdmin();
    fitnessClassService.addClass(saveClass(admin, day, 14, 10));
    fitnessClassService.addClass(saveClass(admin, day, 8, 10));
    fitnessClassService.addClass(saveClass(admin, day.plusDays(1), 10, 10));
    fitnessClassService.addClass(saveClass(admin, day.plusDays(2), 10, 10));      // after the period

    assertThat(fitnessClassService.getClasses(day, day.plusDays(1)))
        .extracting(FitnessClassDTO::startTime)
        .containsExactly(LocalTime.of(8, 0), LocalTime.of(14, 0), LocalTime.of(10, 0));
  }

  @Test
  @Order(21)
  void raisingTheCapacityMovesWaitingMembersIn() {
    int admin = newAdmin();
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int ida = newMember("Ida Poulsen");
    int yogaClass = newClass(day.atTime(10, 0), 1);
    bookingService.bookClass(emma, yogaClass);
    bookingService.joinWaitingList(lars, yogaClass);
    bookingService.joinWaitingList(ida, yogaClass);

    FitnessClassDTO updated = fitnessClassService.updateClass(yogaClass, saveClass(admin, day, 10, 2));

    assertThat(updated.booked()).isEqualTo(2);
    assertThat(updated.waiting()).isEqualTo(1);
    assertThat(bookingService.getParticipants(yogaClass).bookings())
        .extracting(BookingDTO::memberId).containsExactlyInAnyOrder(emma, lars);
  }

  @Test
  @Order(22)
  void cancellingAClassRemovesBookingsAndWaitingListAndTellsTheBookedMembers() {
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 1);
    bookingService.bookClass(emma, yogaClass);
    bookingService.joinWaitingList(lars, yogaClass);

    FitnessClassDTO cancelled = fitnessClassService.cancelClass(yogaClass, anna.getUserId());

    assertThat(cancelled.status()).isEqualTo(FitnessClass.CANCELLED);
    assertThat(cancelled.booked()).isZero();
    assertThat(cancelled.waiting()).isZero();
    // only the booked member (Emma) is told, not the waiting list
    ArgumentCaptor<NotificationEvent> event = ArgumentCaptor.forClass(NotificationEvent.class);
    verify(rabbitTemplate).convertAndSend(eq("gym.events"), eq("class.cancelled"), event.capture());
    assertThat(event.getValue().memberId()).isEqualTo(emma);
    assertThat(event.getValue().title()).isEqualTo("Class cancelled: Yoga");
    verify(rabbitTemplate, never()).convertAndSend(eq("gym.events"), eq("booking.moved-from-waiting-list"),
        any(NotificationEvent.class));
  }

  // ---------- Boundary ----------

  @Test
  @Order(30)
  void capacityMustBeFrom1To15() {
    int admin = newAdmin();

    assertThatThrownBy(() -> fitnessClassService.addClass(saveClass(admin, day, 8, 0)))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("The capacity must be from 1 to 15.");
    assertThatThrownBy(() -> fitnessClassService.addClass(saveClass(admin, day, 8, 16)))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("The capacity must be from 1 to 15.");
    assertThat(fitnessClassService.addClass(saveClass(admin, day, 8, 1)).capacity()).isEqualTo(1);
    assertThat(fitnessClassService.addClass(saveClass(admin, day, 10, 15)).capacity()).isEqualTo(15);
  }

  @Test
  @Order(31)
  void classMayStartWhenTheOtherOneEnds() {
    int admin = newAdmin();
    fitnessClassService.addClass(saveClass(admin, day, 10, 10));                  // 10:00-11:00

    assertThat(fitnessClassService.addClass(saveClass(admin, day, 11, 10))).isNotNull();   // 11:00-12:00
    assertThat(fitnessClassService.addClass(saveClass(admin, day, 9, 10))).isNotNull();    // 09:00-10:00
  }

  @Test
  @Order(32)
  void capacityCanBeLoweredToTheBookingsButNotBelow() {
    int admin = newAdmin();
    int emma = newMember("Emma Larsen");
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 5);
    bookingService.bookClass(emma, yogaClass);
    bookingService.bookClass(lars, yogaClass);

    assertThat(fitnessClassService.updateClass(yogaClass, saveClass(admin, day, 10, 2)).freePlaces()).isZero();
    assertThatThrownBy(() -> fitnessClassService.updateClass(yogaClass, saveClass(admin, day, 10, 1)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("The capacity can not be lower than the 2 places that are already booked.");
  }

  // ---------- Exception ----------

  @Test
  @Order(40)
  void overlappingClassIsRefused() {
    int admin = newAdmin();
    fitnessClassService.addClass(saveClass(admin, day, 10, 10));                  // 10:00-11:00
    SaveFitnessClassDTO overlapping = new SaveFitnessClassDTO(admin, yoga.getClassTypeId(), anna.getUserId(), day,
        LocalTime.of(10, 30), LocalTime.of(11, 30), 10);

    assertThatThrownBy(() -> fitnessClassService.addClass(overlapping))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("The room is already used by Yoga from 10:00 to 11:00.");
  }

  @Test
  @Order(41)
  void endTimeBeforeStartTimeIsRefused() {
    int admin = newAdmin();
    SaveFitnessClassDTO backwards = new SaveFitnessClassDTO(admin, yoga.getClassTypeId(), anna.getUserId(), day,
        LocalTime.of(11, 0), LocalTime.of(10, 0), 10);

    assertThatThrownBy(() -> fitnessClassService.addClass(backwards))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("The end time must be after the start time.");
  }

  @Test
  @Order(42)
  void classInThePastIsRefused() {
    int admin = newAdmin();

    assertThatThrownBy(() -> fitnessClassService.addClass(saveClass(admin, LocalDate.now().minusDays(1), 10, 10)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("A class can not be scheduled in the past.");
  }

  @Test
  @Order(43)
  void missingDateOrTimeIsRefused() {
    int admin = newAdmin();
    SaveFitnessClassDTO noDate = new SaveFitnessClassDTO(admin, yoga.getClassTypeId(), anna.getUserId(), null,
        LocalTime.of(10, 0), LocalTime.of(11, 0), 10);

    assertThatThrownBy(() -> fitnessClassService.addClass(noDate))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("Date, start time and end time are required.");
  }

  @Test
  @Order(44)
  void deactivatedClassTypeCanNotBeUsedForNewClasses() {
    int admin = newAdmin();
    yoga.setActive(false);
    classTypeRepository.save(yoga);

    assertThatThrownBy(() -> fitnessClassService.addClass(saveClass(admin, day, 10, 10)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("The class type Yoga is deactivated and can not be used for new classes.");
  }

  @Test
  @Order(45)
  void bookedClassCanOnlyChangeCapacityAndTrainer() {
    int admin = newAdmin();
    int lars = newMember("Lars Hansen");
    int yogaClass = newClass(day.atTime(10, 0), 5);
    bookingService.bookClass(lars, yogaClass);

    // moving it would ignore the booked members, so it has to be cancelled and scheduled again
    assertThatThrownBy(() -> fitnessClassService.updateClass(yogaClass, saveClass(admin, day, 12, 5)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("Members have booked this class, so only the capacity and the trainer can be changed."
            + " To move it, cancel it and schedule a new class.");
    assertThat(fitnessClassService.updateClass(yogaClass, saveClass(admin, day, 10, 8)).capacity()).isEqualTo(8);
  }

  @Test
  @Order(46)
  void trainerCanNotChangeAnotherTrainersClass() {
    int mikkel = newTrainer("Mikkel Holm");
    int annasClass = newClass(day.atTime(10, 0), 10);

    assertThatThrownBy(() -> fitnessClassService.updateClass(annasClass, saveClass(mikkel, day, 10, 12)))
        .isInstanceOf(NotAllowedException.class)
        .hasMessage("A trainer can only change their own classes.");
    assertThatThrownBy(() -> fitnessClassService.cancelClass(annasClass, mikkel))
        .isInstanceOf(NotAllowedException.class)
        .hasMessage("A trainer can only change their own classes.");
  }

  @Test
  @Order(47)
  void memberCanNotScheduleClasses() {
    int lars = newMember("Lars Hansen");

    assertThatThrownBy(() -> fitnessClassService.addClass(saveClass(lars, day, 10, 10)))
        .isInstanceOf(NotAllowedException.class)
        .hasMessage("Only trainers and admins can schedule, edit and cancel classes.");
  }

  @Test
  @Order(48)
  void cancelledClassCanNotBeChanged() {
    int admin = newAdmin();
    int yogaClass = newClass(day.atTime(10, 0), 10);
    fitnessClassService.cancelClass(yogaClass, admin);

    assertThatThrownBy(() -> fitnessClassService.updateClass(yogaClass, saveClass(admin, day, 10, 12)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("This class is cancelled.");
  }

  @Test
  @Order(49)
  void startedClassCanNotBeChangedOrCancelled() {
    skipNearMidnight();
    int admin = newAdmin();
    int started = newClass(inMinutes(-10), 10);

    assertThatThrownBy(() -> fitnessClassService.cancelClass(started, admin))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("A class that has started can not be changed or cancelled.");
  }
}
