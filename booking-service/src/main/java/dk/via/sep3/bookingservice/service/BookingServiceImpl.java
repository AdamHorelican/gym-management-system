package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.BookingDTO;
import dk.via.sep3.bookingservice.dto.ParticipantsDTO;
import dk.via.sep3.bookingservice.dto.WaitingListEntryDTO;
import dk.via.sep3.bookingservice.exception.NotFoundException;
import dk.via.sep3.bookingservice.exception.RuleViolationException;
import dk.via.sep3.bookingservice.model.Booking;
import dk.via.sep3.bookingservice.model.CheckIn;
import dk.via.sep3.bookingservice.model.FitnessClass;
import dk.via.sep3.bookingservice.model.Member;
import dk.via.sep3.bookingservice.model.Membership;
import dk.via.sep3.bookingservice.model.User;
import dk.via.sep3.bookingservice.model.WaitingListEntry;
import dk.via.sep3.bookingservice.repository.BookingRepository;
import dk.via.sep3.bookingservice.repository.CheckInRepository;
import dk.via.sep3.bookingservice.repository.FitnessClassRepository;
import dk.via.sep3.bookingservice.repository.MembershipRepository;
import dk.via.sep3.bookingservice.repository.UserRepository;
import dk.via.sep3.bookingservice.repository.WaitingListEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class BookingServiceImpl implements BookingService {
  private static final Logger log = LoggerFactory.getLogger(BookingServiceImpl.class);

  private final FitnessClassRepository fitnessClassRepository;
  private final UserRepository userRepository;
  private final MembershipRepository membershipRepository;
  private final BookingRepository bookingRepository;
  private final CheckInRepository checkInRepository;
  private final WaitingListEntryRepository waitingListEntryRepository;
  private final NotificationPublisher notificationPublisher;

  @Autowired
  public BookingServiceImpl(FitnessClassRepository fitnessClassRepository, UserRepository userRepository,
      MembershipRepository membershipRepository, BookingRepository bookingRepository,
      CheckInRepository checkInRepository, WaitingListEntryRepository waitingListEntryRepository,
      NotificationPublisher notificationPublisher) {
    this.fitnessClassRepository = fitnessClassRepository;
    this.userRepository = userRepository;
    this.membershipRepository = membershipRepository;
    this.bookingRepository = bookingRepository;
    this.checkInRepository = checkInRepository;
    this.waitingListEntryRepository = waitingListEntryRepository;
    this.notificationPublisher = notificationPublisher;
  }

  @Override
  @Transactional
  public BookingDTO bookClass(int memberId, int classId) {
    // lock the class row first: a second booking of the same class waits here until this one is committed,
    // so two members can never both take the last place
    FitnessClass fitnessClass = lockClass(classId);
    // lock the member too: the same member booking two classes at once can not pass the weekly limit
    Member member = lockMember(memberId);

    if (bookingRepository.findByFitnessClassAndMember(fitnessClass, member) != null) {
      throw new RuleViolationException("You have already booked this class.");
    }
    if (waitingListEntryRepository.findByFitnessClassAndMember(fitnessClass, member) != null) {
      throw new RuleViolationException("You are on the waiting list for this class.");
    }
    checkMemberMayBook(member, fitnessClass);
    if (bookingRepository.countByFitnessClass(fitnessClass) >= fitnessClass.getCapacity()) {
      if (waitingListIsOpen(fitnessClass)) {
        throw new RuleViolationException("The class is full. You can join the waiting list.");
      }
      throw new RuleViolationException("The class is full and its waiting list has closed.");
    }

    Booking booking = bookingRepository.save(new Booking(null, fitnessClass, member, now()));
    notificationPublisher.bookingConfirmed(booking);
    log.info("Added {}", booking);
    return mapToBookingDTO(booking);
  }

  @Override
  @Transactional
  public void cancelBooking(int memberId, int classId) {
    FitnessClass fitnessClass = lockClass(classId);
    Booking booking = bookingRepository.findByFitnessClassAndMember(fitnessClass, findMember(memberId));
    if (booking == null) {
      throw new NotFoundException("You have no booking for this class.");
    }
    if (hasStarted(fitnessClass)) {
      throw new RuleViolationException("The class has already started, so the booking can not be cancelled.");
    }
    // the booking is deleted, so it no longer counts toward the weekly limit
    deleteBooking(booking);
    log.info("Cancelled {}", booking);
    fillFreePlaces(fitnessClass);
  }

  @Override
  public List<BookingDTO> getBookingsForMember(int memberId) {
    List<BookingDTO> bookings = new ArrayList<>();
    for (Booking booking : bookingRepository.findBookingsOfMember(findMember(memberId))) {
      bookings.add(mapToBookingDTO(booking));
    }
    return bookings;
  }

  @Override
  @Transactional
  public WaitingListEntryDTO joinWaitingList(int memberId, int classId) {
    FitnessClass fitnessClass = lockClass(classId);
    Member member = findMember(memberId);

    if (bookingRepository.findByFitnessClassAndMember(fitnessClass, member) != null) {
      throw new RuleViolationException("You have already booked this class.");
    }
    if (waitingListEntryRepository.findByFitnessClassAndMember(fitnessClass, member) != null) {
      throw new RuleViolationException("You are already on the waiting list for this class.");
    }
    checkMemberMayBook(member, fitnessClass);
    if (bookingRepository.countByFitnessClass(fitnessClass) < fitnessClass.getCapacity()) {
      throw new RuleViolationException("The class still has free places, so you can book it.");
    }
    if (!waitingListIsOpen(fitnessClass)) {
      throw new RuleViolationException("The waiting list closes " + GymRules.WAITING_LIST_CLOSES_HOURS
          + " hours before the class starts.");
    }

    WaitingListEntry entry = waitingListEntryRepository.save(new WaitingListEntry(null, fitnessClass, member, now()));
    log.info("Added {}", entry);
    return mapToWaitingListEntryDTO(entry, positionOf(entry));
  }

  @Override
  @Transactional
  public void leaveWaitingList(int memberId, int classId) {
    FitnessClass fitnessClass = lockClass(classId);
    WaitingListEntry entry = waitingListEntryRepository.findByFitnessClassAndMember(fitnessClass,
        findMember(memberId));
    if (entry == null) {
      throw new NotFoundException("You are not on the waiting list for this class.");
    }
    // positions are counted from joinedAt, so the members behind move up one position by themselves
    waitingListEntryRepository.delete(entry);
    log.info("Removed {}", entry);
  }

  @Override
  public List<WaitingListEntryDTO> getWaitingListForMember(int memberId) {
    List<WaitingListEntryDTO> entries = new ArrayList<>();
    for (WaitingListEntry entry : waitingListEntryRepository.findByMember(findMember(memberId))) {
      entries.add(mapToWaitingListEntryDTO(entry, positionOf(entry)));
    }
    entries.sort(Comparator.comparing(WaitingListEntryDTO::date).thenComparing(WaitingListEntryDTO::startTime));
    return entries;
  }

  @Override
  @Transactional
  public BookingDTO checkIn(int memberId, int classId) {
    FitnessClass fitnessClass = lockClass(classId);
    Booking booking = bookingRepository.findByFitnessClassAndMember(fitnessClass, findMember(memberId));
    if (booking == null) {
      throw new NotFoundException("You have no booking for this class.");
    }
    LocalDateTime now = LocalDateTime.now();
    if (now.isBefore(startOf(fitnessClass).minusMinutes(GymRules.CHECK_IN_OPENS_MINUTES))) {
      throw new RuleViolationException("Check-in opens " + GymRules.CHECK_IN_OPENS_MINUTES
          + " minutes before the class starts.");
    }
    if (now.isAfter(endOf(fitnessClass))) {
      throw new RuleViolationException("The class has already ended.");
    }
    if (checkInRepository.findByBooking(booking) == null) {     // checking in twice changes nothing
      CheckIn checkIn = checkInRepository.save(new CheckIn(null, booking, now()));
      log.info("Added {}", checkIn);
    }
    return mapToBookingDTO(booking);
  }

  @Override
  public ParticipantsDTO getParticipants(int classId) {
    FitnessClass fitnessClass = fitnessClassRepository.findById(classId).orElse(null);
    if (fitnessClass == null) {
      throw new NotFoundException("Class " + classId + " does not exist.");
    }
    List<BookingDTO> bookings = new ArrayList<>();
    for (Booking booking : bookingRepository.findByFitnessClassOrderByBookedAtAsc(fitnessClass)) {
      bookings.add(mapToBookingDTO(booking));
    }
    List<WaitingListEntryDTO> waitingList = new ArrayList<>();
    int position = 1;
    for (WaitingListEntry entry : waitingListEntryRepository.findByFitnessClassOrderByJoinedAtAscEntryIdAsc(
        fitnessClass)) {
      waitingList.add(mapToWaitingListEntryDTO(entry, position));
      position++;
    }
    return new ParticipantsDTO(bookings, waitingList);
  }

  @Override
  @Transactional
  public void moveWaitingMembersIntoClass(int classId) {
    fillFreePlaces(lockClass(classId));
  }

  // moves the first members on the waiting list into the free places of a (locked) class
  private void fillFreePlaces(FitnessClass fitnessClass) {
    // less than 2 hours before the class nobody is moved in: the free place is for anyone to book
    if (FitnessClass.CANCELLED.equals(fitnessClass.getStatus()) || !waitingListIsOpen(fitnessClass)) {
      return;
    }
    long freePlaces = fitnessClass.getCapacity() - bookingRepository.countByFitnessClass(fitnessClass);
    for (WaitingListEntry entry : waitingListEntryRepository.findByFitnessClassOrderByJoinedAtAscEntryIdAsc(
        fitnessClass)) {
      if (freePlaces <= 0) {
        return;
      }
      Member member = lockMember(entry.getMember().getUserId());
      // a member who has already used 2 classes that week is skipped and stays on the list
      if (!mayBook(member, fitnessClass)) {
        continue;
      }
      waitingListEntryRepository.delete(entry);
      Booking booking = bookingRepository.save(new Booking(null, fitnessClass, member, now()));
      notificationPublisher.movedFromWaitingList(booking);   // no accept or decline, the member is notified
      log.info("Moved from the waiting list: {}", booking);
      freePlaces--;
    }
  }

  // the rules for booking a class and for joining its waiting list
  private void checkMemberMayBook(Member member, FitnessClass fitnessClass) {
    if (FitnessClass.CANCELLED.equals(fitnessClass.getStatus())) {
      throw new RuleViolationException("This class is cancelled.");
    }
    if (hasStarted(fitnessClass)) {
      throw new RuleViolationException("This class has already started.");
    }
    if (fitnessClass.getDate().isAfter(LocalDate.now().plusDays(GymRules.BOOKING_DAYS_AHEAD))) {
      throw new RuleViolationException("Classes can be booked up to " + GymRules.BOOKING_DAYS_AHEAD
          + " days ahead.");
    }
    if (!member.isActive()) {
      throw new RuleViolationException("This account is deactivated.");
    }
    if (!hasActiveMembership(member)) {
      throw new RuleViolationException("Your membership has ended. Extend it on the Membership page.");
    }
    if (classesBookedInWeek(member, fitnessClass.getDate()) >= GymRules.WEEKLY_LIMIT) {
      throw new RuleViolationException("You have already booked " + GymRules.WEEKLY_LIMIT
          + " classes in that week (Monday to Sunday).");
    }
  }

  // the same rules as checkMemberMayBook, as true/false, for the members on the waiting list
  private boolean mayBook(Member member, FitnessClass fitnessClass) {
    return member.isActive() && hasActiveMembership(member)
        && classesBookedInWeek(member, fitnessClass.getDate()) < GymRules.WEEKLY_LIMIT;
  }

  private boolean hasActiveMembership(Member member) {
    Membership membership = membershipRepository.findByMember(member);
    return membership != null && !membership.getEndDate().isBefore(LocalDate.now());
  }

  // booked classes in the Monday-to-Sunday week of the date
  private long classesBookedInWeek(Member member, LocalDate date) {
    LocalDate monday = date.with(DayOfWeek.MONDAY);
    return bookingRepository.countBookingsInWeek(member, monday, monday.plusDays(6));
  }

  // the waiting list is open until 2 hours before the class starts
  private boolean waitingListIsOpen(FitnessClass fitnessClass) {
    return LocalDateTime.now().isBefore(startOf(fitnessClass).minusHours(GymRules.WAITING_LIST_CLOSES_HOURS));
  }

  private boolean hasStarted(FitnessClass fitnessClass) {
    return !LocalDateTime.now().isBefore(startOf(fitnessClass));
  }

  private LocalDateTime startOf(FitnessClass fitnessClass) {
    return fitnessClass.getDate().atTime(fitnessClass.getStartTime());
  }

  private LocalDateTime endOf(FitnessClass fitnessClass) {
    return fitnessClass.getDate().atTime(fitnessClass.getEndTime());
  }

  // the time now without nanoseconds, so it looks tidy in the database and in JSON
  private LocalDateTime now() {
    return LocalDateTime.now().withNano(0);
  }

  // the class with this id, locked until the transaction ends (SELECT ... FOR UPDATE)
  private FitnessClass lockClass(int classId) {
    FitnessClass fitnessClass = fitnessClassRepository.findByIdForUpdate(classId);
    if (fitnessClass == null) {
      throw new NotFoundException("Class " + classId + " does not exist.");
    }
    return fitnessClass;
  }

  // the member with this id, locked until the transaction ends
  private Member lockMember(int memberId) {
    User user = userRepository.findByIdForUpdate(memberId);
    if (!(user instanceof Member member)) {
      throw new NotFoundException("Member " + memberId + " does not exist.");
    }
    return member;
  }

  private Member findMember(int memberId) {
    User user = userRepository.findById(memberId).orElse(null);
    if (!(user instanceof Member member)) {
      throw new NotFoundException("Member " + memberId + " does not exist.");
    }
    return member;
  }

  // deletes a booking together with its check-in
  private void deleteBooking(Booking booking) {
    CheckIn checkIn = checkInRepository.findByBooking(booking);
    if (checkIn != null) {
      checkInRepository.delete(checkIn);
    }
    bookingRepository.delete(booking);
  }

  // 1 = first on the waiting list of the class
  private int positionOf(WaitingListEntry entry) {
    int position = 1;
    for (WaitingListEntry other : waitingListEntryRepository.findByFitnessClassOrderByJoinedAtAscEntryIdAsc(
        entry.getFitnessClass())) {
      if (other.getEntryId().equals(entry.getEntryId())) {
        return position;
      }
      position++;
    }
    return position;
  }

  private BookingDTO mapToBookingDTO(Booking booking) {
    FitnessClass fitnessClass = booking.getFitnessClass();
    boolean checkedIn = checkInRepository.findByBooking(booking) != null;
    return new BookingDTO(booking.getBookingId(), fitnessClass.getClassId(), fitnessClass.getClassType().getName(),
        fitnessClass.getTrainer().getName(), fitnessClass.getDate(), fitnessClass.getStartTime(),
        fitnessClass.getEndTime(), booking.getMember().getUserId(), booking.getMember().getName(),
        booking.getBookedAt(), checkedIn);
  }

  private WaitingListEntryDTO mapToWaitingListEntryDTO(WaitingListEntry entry, int position) {
    FitnessClass fitnessClass = entry.getFitnessClass();
    return new WaitingListEntryDTO(entry.getEntryId(), fitnessClass.getClassId(),
        fitnessClass.getClassType().getName(), fitnessClass.getDate(), fitnessClass.getStartTime(),
        fitnessClass.getEndTime(), entry.getMember().getUserId(), entry.getMember().getName(), entry.getJoinedAt(),
        position);
  }
}
