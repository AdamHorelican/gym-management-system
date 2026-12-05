package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.ClassTypeStatisticsDTO;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.bookingservice.model.Booking;
import dk.via.sep3.bookingservice.model.ClassType;
import dk.via.sep3.bookingservice.model.FitnessClass;
import dk.via.sep3.bookingservice.repository.BookingRepository;
import dk.via.sep3.bookingservice.repository.CheckInRepository;
import dk.via.sep3.bookingservice.repository.ClassTypeRepository;
import dk.via.sep3.bookingservice.repository.FitnessClassRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

@Service
public class StatisticsServiceImpl implements StatisticsService {
  private final ClassTypeRepository classTypeRepository;
  private final FitnessClassRepository fitnessClassRepository;
  private final BookingRepository bookingRepository;
  private final CheckInRepository checkInRepository;

  @Autowired
  public StatisticsServiceImpl(ClassTypeRepository classTypeRepository,
      FitnessClassRepository fitnessClassRepository, BookingRepository bookingRepository,
      CheckInRepository checkInRepository) {
    this.classTypeRepository = classTypeRepository;
    this.fitnessClassRepository = fitnessClassRepository;
    this.bookingRepository = bookingRepository;
    this.checkInRepository = checkInRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public List<ClassTypeStatisticsDTO> getStatistics(LocalDate from, LocalDate to) {
    if (from == null || to == null || to.isBefore(from)) {
      throw new InvalidInputException("Choose a period: a from date and a to date that is not before it.");
    }

    List<ClassType> classTypes = classTypeRepository.findAll();
    List<FitnessClass> classes = fitnessClassRepository.findClassesBetween(from, to);
    List<Booking> bookings = bookingRepository.findBookingsBetween(from, to);
    Set<Integer> checkedIn = new HashSet<>(checkInRepository.findCheckedInBookingIdsBetween(from, to));

    Map<Integer, List<Booking>> bookingsByClass = new HashMap<>();
    for (Booking booking : bookings) {
      bookingsByClass.computeIfAbsent(booking.getFitnessClass().getClassId(), classId -> new ArrayList<>())
              .add(booking);
    }

    LocalDateTime now = LocalDateTime.now();
    List<ClassTypeStatisticsDTO> statistics = new ArrayList<>();
    for (ClassType classType : classTypes) {
      int classCount = 0;
      int bookingCount = 0;
      int checkInCount = 0;
      double fullPercentSum = 0;
      int ageSum = 0;
      int ageCount = 0;
      for (FitnessClass fitnessClass : classes) {
        boolean sameType = fitnessClass.getClassType().getClassTypeId().equals(classType.getClassTypeId());
        boolean ended = fitnessClass.getDate().atTime(fitnessClass.getEndTime()).isBefore(now);
        if (!sameType || !ended || !FitnessClass.SCHEDULED.equals(fitnessClass.getStatus())) {
          continue;
        }
        List<Booking> classBookings = bookingsByClass.getOrDefault(fitnessClass.getClassId(), List.of());
        classCount++;
        bookingCount += classBookings.size();
        fullPercentSum += 100.0 * classBookings.size() / fitnessClass.getCapacity();
        for (Booking booking : classBookings) {
          if (checkedIn.contains(booking.getBookingId())) {
            checkInCount++;
          }
          LocalDate dateOfBirth = booking.getMember().getDateOfBirth();
          if (dateOfBirth != null) {
            ageSum += Period.between(dateOfBirth, fitnessClass.getDate()).getYears();
            ageCount++;
          }
        }
      }
      if (classCount > 0) {
        int attendanceRate = bookingCount == 0 ? 0 : (int) Math.round(100.0 * checkInCount / bookingCount);
        int averageFullPercent = (int) Math.round(fullPercentSum / classCount);
        int averageAge = ageCount == 0 ? 0 : (int) Math.round((double) ageSum / ageCount);
        statistics.add(new ClassTypeStatisticsDTO(classType.getClassTypeId(), classType.getName(), classCount,
                bookingCount, checkInCount, attendanceRate, averageFullPercent, averageAge));
      }
    }

    statistics.sort((a, b) -> Integer.compare(b.bookings(), a.bookings()));
    return statistics;
  }
}
