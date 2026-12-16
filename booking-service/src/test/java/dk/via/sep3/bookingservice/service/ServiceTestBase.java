package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.CreateUserDTO;
import dk.via.sep3.bookingservice.dto.SaveFitnessClassDTO;
import dk.via.sep3.bookingservice.model.Booking;
import dk.via.sep3.bookingservice.model.ClassType;
import dk.via.sep3.bookingservice.model.FitnessClass;
import dk.via.sep3.bookingservice.model.Member;
import dk.via.sep3.bookingservice.model.Membership;
import dk.via.sep3.bookingservice.model.Trainer;
import dk.via.sep3.bookingservice.repository.BookingRepository;
import dk.via.sep3.bookingservice.repository.CheckInRepository;
import dk.via.sep3.bookingservice.repository.ClassTypeRepository;
import dk.via.sep3.bookingservice.repository.FitnessClassRepository;
import dk.via.sep3.bookingservice.repository.MembershipRepository;
import dk.via.sep3.bookingservice.repository.UserRepository;
import dk.via.sep3.bookingservice.repository.WaitingListEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

// The white-box tests run the real service classes on an in-memory H2 database (application-test.properties).
// Every test starts with an empty database that only has the class type Yoga and the trainer Anna.
@SpringBootTest
@ActiveProfiles("test")                        // H2 instead of PostgreSQL, no first admin, no .env needed
abstract class ServiceTestBase {

  @Autowired UserService userService;
  @Autowired BookingService bookingService;
  @Autowired FitnessClassService fitnessClassService;
  @Autowired ClassTypeService classTypeService;
  @Autowired StatisticsService statisticsService;
  @Autowired UserRepository userRepository;
  @Autowired MembershipRepository membershipRepository;
  @Autowired ClassTypeRepository classTypeRepository;
  @Autowired FitnessClassRepository fitnessClassRepository;
  @Autowired BookingRepository bookingRepository;
  @Autowired CheckInRepository checkInRepository;
  @Autowired WaitingListEntryRepository waitingListEntryRepository;
  @MockitoBean RabbitTemplate rabbitTemplate;  // no RabbitMQ in the tests: they check what would be sent

  ClassType yoga;
  Trainer anna;
  LocalDate day;                               // 3 days ahead: bookable and more than 2 hours away

  @BeforeEach
  void resetDatabase() {
    // children first because of the foreign keys
    checkInRepository.deleteAll();
    bookingRepository.deleteAll();
    waitingListEntryRepository.deleteAll();
    fitnessClassRepository.deleteAll();
    membershipRepository.deleteAll();
    userRepository.deleteAll();
    classTypeRepository.deleteAll();

    yoga = classTypeRepository.save(new ClassType(null, "Yoga", "Breathing and balance", true));
    anna = userRepository.save(new Trainer(null, "Anna Jensen", "anna@example.com", "", "not-a-hash", true));
    day = LocalDate.now().plusDays(3);
  }

  // a member born on 1 January 2000 whose membership ends in 1 month; the email is made from the name
  int newMember(String name) {
    return userService.addUser(new CreateUserDTO("MEMBER", name, emailOf(name), "", "secret",
        LocalDate.of(2000, 1, 1), LocalDate.now().plusMonths(1))).id();
  }

  int newTrainer(String name) {
    return userService.addUser(new CreateUserDTO("TRAINER", name, emailOf(name), "", "secret", null, null)).id();
  }

  int newAdmin() {
    return userService.addUser(new CreateUserDTO("ADMIN", "Admin", "admin@example.com", "", "admin", null, null)).id();
  }

  String emailOf(String name) {
    return name.toLowerCase().replace(' ', '.') + "@example.com";
  }

  // a Yoga class of 1 hour with Anna, saved directly, so it can also be in the past or start soon
  int newClass(LocalDateTime start, int capacity) {
    FitnessClass fitnessClass = new FitnessClass(null, yoga, anna, start.toLocalDate(), start.toLocalTime(),
        start.toLocalTime().plusHours(1), capacity, FitnessClass.SCHEDULED);
    return fitnessClassRepository.save(fitnessClass).getClassId();
  }

  // a booking saved directly, for classes that can not be booked any more (started or in the past)
  Booking saveBooking(int memberId, int classId, LocalDateTime bookedAt) {
    return bookingRepository.save(new Booking(null, fitnessClassRepository.findById(classId).orElseThrow(),
        member(memberId), bookedAt));
  }

  // what a trainer or admin sends to schedule or edit a Yoga class with Anna from hour:00 to hour+1:00
  SaveFitnessClassDTO saveClass(int callerId, LocalDate date, int hour, int capacity) {
    return new SaveFitnessClassDTO(callerId, yoga.getClassTypeId(), anna.getUserId(), date, LocalTime.of(hour, 0),
        LocalTime.of(hour + 1, 0), capacity);
  }

  Member member(int memberId) {
    return (Member) userRepository.findById(memberId).orElseThrow();
  }

  void setMembershipEnd(int memberId, LocalDate endDate) {
    Membership membership = membershipRepository.findByMember(member(memberId));
    membership.setEndDate(endDate);
    membershipRepository.save(membership);
  }

  // now + minutes, without seconds
  LocalDateTime inMinutes(int minutes) {
    return LocalDateTime.now().plusMinutes(minutes).withSecond(0).withNano(0);
  }

  // tests with classes that start soon or have just started are skipped near midnight,
  // because those classes must start and end on the same day
  void skipNearMidnight() {
    LocalTime now = LocalTime.now();
    assumeTrue(now.isAfter(LocalTime.of(3, 0)) && now.isBefore(LocalTime.of(21, 0)));
  }
}
