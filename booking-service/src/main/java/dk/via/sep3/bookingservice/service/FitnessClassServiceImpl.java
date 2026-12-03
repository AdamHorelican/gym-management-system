package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.FitnessClassDTO;
import dk.via.sep3.bookingservice.dto.SaveFitnessClassDTO;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.bookingservice.exception.NotAllowedException;
import dk.via.sep3.bookingservice.exception.NotFoundException;
import dk.via.sep3.bookingservice.exception.RuleViolationException;
import dk.via.sep3.bookingservice.model.Admin;
import dk.via.sep3.bookingservice.model.Booking;
import dk.via.sep3.bookingservice.model.CheckIn;
import dk.via.sep3.bookingservice.model.ClassType;
import dk.via.sep3.bookingservice.model.FitnessClass;
import dk.via.sep3.bookingservice.model.Trainer;
import dk.via.sep3.bookingservice.model.User;
import dk.via.sep3.bookingservice.repository.BookingRepository;
import dk.via.sep3.bookingservice.repository.CheckInRepository;
import dk.via.sep3.bookingservice.repository.ClassTypeRepository;
import dk.via.sep3.bookingservice.repository.FitnessClassRepository;
import dk.via.sep3.bookingservice.repository.UserRepository;
import dk.via.sep3.bookingservice.repository.WaitingListEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class FitnessClassServiceImpl implements FitnessClassService {
  private static final Logger log = LoggerFactory.getLogger(FitnessClassServiceImpl.class);

  private final FitnessClassRepository fitnessClassRepository;
  private final ClassTypeRepository classTypeRepository;
  private final UserRepository userRepository;
  private final BookingRepository bookingRepository;
  private final CheckInRepository checkInRepository;
  private final WaitingListEntryRepository waitingListEntryRepository;
  private final BookingService bookingService;
  private final NotificationPublisher notificationPublisher;

  @Autowired
  public FitnessClassServiceImpl(FitnessClassRepository fitnessClassRepository,
      ClassTypeRepository classTypeRepository, UserRepository userRepository, BookingRepository bookingRepository,
      CheckInRepository checkInRepository, WaitingListEntryRepository waitingListEntryRepository,
      BookingService bookingService, NotificationPublisher notificationPublisher) {
    this.fitnessClassRepository = fitnessClassRepository;
    this.classTypeRepository = classTypeRepository;
    this.userRepository = userRepository;
    this.bookingRepository = bookingRepository;
    this.checkInRepository = checkInRepository;
    this.waitingListEntryRepository = waitingListEntryRepository;
    this.bookingService = bookingService;
    this.notificationPublisher = notificationPublisher;
  }

  @Override
  public FitnessClassDTO getClassById(int id) {
    FitnessClass fitnessClass = fitnessClassRepository.findById(id).orElse(null);
    if (fitnessClass == null) {
      return null;
    }
    return mapToFitnessClassDTO(fitnessClass);
  }

  @Override
  public List<FitnessClassDTO> getClasses(LocalDate from, LocalDate to) {
    if (from == null || to == null) {
      throw new InvalidInputException("Give a from date and a to date.");
    }
    List<FitnessClassDTO> classes = new ArrayList<>();
    for (FitnessClass fitnessClass : fitnessClassRepository.findByDateBetweenOrderByDateAscStartTimeAsc(from, to)) {
      classes.add(mapToFitnessClassDTO(fitnessClass));
    }
    return classes;
  }

  @Override
  public List<FitnessClassDTO> getClassesByTrainer(int trainerId) {
    User user = userRepository.findById(trainerId).orElse(null);
    if (!(user instanceof Trainer trainer)) {
      throw new NotFoundException("Trainer " + trainerId + " does not exist.");
    }
    List<FitnessClassDTO> classes = new ArrayList<>();
    for (FitnessClass fitnessClass : fitnessClassRepository.findByTrainerOrderByDateAscStartTimeAsc(trainer)) {
      classes.add(mapToFitnessClassDTO(fitnessClass));
    }
    return classes;
  }

  @Override
  @Transactional
  public FitnessClassDTO addClass(SaveFitnessClassDTO dto) {
    User caller = findCaller(dto.callerId());
    // a trainer schedules their own classes, an admin chooses the trainer
    Trainer trainer = caller instanceof Trainer callerTrainer ? callerTrainer : findActiveTrainer(dto.trainerId());
    ClassType classType = findClassType(dto.classTypeId());
    if (!classType.isActive()) {
      throw new RuleViolationException("The class type " + classType.getName()
          + " is deactivated and can not be used for new classes.");
    }
    checkTimeAndCapacity(dto, null);

    FitnessClass fitnessClass = new FitnessClass(null, classType, trainer, dto.date(), dto.startTime(),
        dto.endTime(), dto.capacity(), FitnessClass.SCHEDULED);
    fitnessClass = fitnessClassRepository.save(fitnessClass);
    log.info("Added {}", fitnessClass);
    return mapToFitnessClassDTO(fitnessClass);
  }

  @Override
  @Transactional
  public FitnessClassDTO updateClass(int id, SaveFitnessClassDTO dto) {
    User caller = findCaller(dto.callerId());
    // lock the class row, so no booking can come in between the capacity check and the change
    FitnessClass fitnessClass = findClassToChange(id, caller);

    Trainer trainer = fitnessClass.getTrainer();
    if (caller instanceof Admin && !trainer.getUserId().equals(dto.trainerId())) {
      trainer = findActiveTrainer(dto.trainerId());          // only an admin can give the class to another trainer
    }
    ClassType classType = findClassType(dto.classTypeId());
    boolean otherType = !classType.getClassTypeId().equals(fitnessClass.getClassType().getClassTypeId());
    if (otherType && !classType.isActive()) {
      throw new RuleViolationException("The class type " + classType.getName() + " is deactivated.");
    }
    checkTimeAndCapacity(dto, fitnessClass.getClassId());
    long booked = bookingRepository.countByFitnessClass(fitnessClass);
    if (dto.capacity() < booked) {
      throw new RuleViolationException("The capacity can not be lower than the " + booked
          + " places that are already booked.");
    }

    fitnessClass.setClassType(classType);
    fitnessClass.setTrainer(trainer);
    fitnessClass.setDate(dto.date());
    fitnessClass.setStartTime(dto.startTime());
    fitnessClass.setEndTime(dto.endTime());
    fitnessClass.setCapacity(dto.capacity());
    fitnessClassRepository.save(fitnessClass);
    log.info("Updated {}", fitnessClass);

    // more places: the first members on the waiting list are moved into them
    bookingService.moveWaitingMembersIntoClass(fitnessClass.getClassId());
    return mapToFitnessClassDTO(fitnessClass);
  }

  @Override
  @Transactional
  public FitnessClassDTO cancelClass(int id, int callerId) {
    User caller = findCaller(callerId);
    FitnessClass fitnessClass = findClassToChange(id, caller);
    fitnessClass.setStatus(FitnessClass.CANCELLED);           // the class is kept, so it can be shown as cancelled
    fitnessClassRepository.save(fitnessClass);

    // all bookings and the waiting list are removed, and every booked member is notified
    for (Booking booking : bookingRepository.findByFitnessClassOrderByBookedAtAsc(fitnessClass)) {
      CheckIn checkIn = checkInRepository.findByBooking(booking);
      if (checkIn != null) {
        checkInRepository.delete(checkIn);
      }
      bookingRepository.delete(booking);
      notificationPublisher.classCancelled(booking.getMember(), fitnessClass);
    }
    waitingListEntryRepository.deleteAll(
        waitingListEntryRepository.findByFitnessClassOrderByJoinedAtAscEntryIdAsc(fitnessClass));
    log.info("Cancelled {}", fitnessClass);
    return mapToFitnessClassDTO(fitnessClass);
  }

  // the logged-in user, who must be a trainer or an admin
  private User findCaller(Integer callerId) {
    User caller = callerId == null ? null : userRepository.findById(callerId).orElse(null);
    if (!(caller instanceof Trainer || caller instanceof Admin) || !caller.isActive()) {
      throw new NotAllowedException("Only trainers and admins can schedule, edit and cancel classes.");
    }
    return caller;
  }

  // the class (locked) if the caller may change it: a trainer only their own classes, an admin any class
  private FitnessClass findClassToChange(int id, User caller) {
    FitnessClass fitnessClass = fitnessClassRepository.findByIdForUpdate(id);
    if (fitnessClass == null) {
      throw new NotFoundException("Class " + id + " does not exist.");
    }
    if (caller instanceof Trainer && !fitnessClass.getTrainer().getUserId().equals(caller.getUserId())) {
      throw new NotAllowedException("A trainer can only change their own classes.");
    }
    if (FitnessClass.CANCELLED.equals(fitnessClass.getStatus())) {
      throw new RuleViolationException("This class is cancelled.");
    }
    if (!LocalDateTime.now().isBefore(fitnessClass.getDate().atTime(fitnessClass.getStartTime()))) {
      throw new RuleViolationException("A class that has started can not be changed or cancelled.");
    }
    return fitnessClass;
  }

  private Trainer findActiveTrainer(Integer trainerId) {
    User user = trainerId == null ? null : userRepository.findById(trainerId).orElse(null);
    if (!(user instanceof Trainer trainer)) {
      throw new InvalidInputException("Choose a trainer.");
    }
    if (!trainer.isActive()) {
      throw new RuleViolationException("The trainer " + trainer.getName() + " is deactivated.");
    }
    return trainer;
  }

  private ClassType findClassType(Integer classTypeId) {
    ClassType classType = classTypeId == null ? null : classTypeRepository.findById(classTypeId).orElse(null);
    if (classType == null) {
      throw new InvalidInputException("Choose a class type.");
    }
    return classType;
  }

  // date and times are set, the class is not in the past, the capacity is 1 to 15 and the room is free
  private void checkTimeAndCapacity(SaveFitnessClassDTO dto, Integer classId) {
    if (dto.date() == null || dto.startTime() == null || dto.endTime() == null) {
      throw new InvalidInputException("Date, start time and end time are required.");
    }
    if (!dto.endTime().isAfter(dto.startTime())) {
      throw new InvalidInputException("The end time must be after the start time.");
    }
    if (dto.capacity() == null || dto.capacity() < GymRules.MIN_CAPACITY || dto.capacity() > GymRules.MAX_CAPACITY) {
      throw new InvalidInputException("The capacity must be from " + GymRules.MIN_CAPACITY + " to "
          + GymRules.MAX_CAPACITY + ".");
    }
    if (!dto.date().atTime(dto.startTime()).isAfter(LocalDateTime.now())) {
      throw new RuleViolationException("A class can not be scheduled in the past.");
    }
    checkRoomIsFree(classId, dto.date(), dto.startTime(), dto.endTime());
  }

  // there is only one class room, so classes can not overlap (classId = the class itself when it is edited)
  private void checkRoomIsFree(Integer classId, LocalDate date, LocalTime start, LocalTime end) {
    for (FitnessClass other : fitnessClassRepository.findByDateAndStatus(date, FitnessClass.SCHEDULED)) {
      boolean sameClass = other.getClassId().equals(classId);
      if (!sameClass && start.isBefore(other.getEndTime()) && other.getStartTime().isBefore(end)) {
        throw new RuleViolationException("The room is already used by " + other.getClassType().getName()
            + " from " + other.getStartTime() + " to " + other.getEndTime() + ".");
      }
    }
  }

  private FitnessClassDTO mapToFitnessClassDTO(FitnessClass fitnessClass) {
    int booked = (int) bookingRepository.countByFitnessClass(fitnessClass);
    int waiting = (int) waitingListEntryRepository.countByFitnessClass(fitnessClass);
    return new FitnessClassDTO(fitnessClass.getClassId(), fitnessClass.getClassType().getClassTypeId(),
        fitnessClass.getClassType().getName(), fitnessClass.getTrainer().getUserId(),
        fitnessClass.getTrainer().getName(), fitnessClass.getDate(), fitnessClass.getStartTime(),
        fitnessClass.getEndTime(), fitnessClass.getCapacity(), fitnessClass.getStatus(), booked,
        Math.max(0, fitnessClass.getCapacity() - booked), waiting);
  }
}
