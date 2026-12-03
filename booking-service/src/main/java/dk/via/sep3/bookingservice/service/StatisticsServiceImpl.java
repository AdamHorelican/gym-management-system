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
  public List<ClassTypeStatisticsDTO> getStatistics(LocalDate from, LocalDate to) {
    if (from == null || to == null || to.isBefore(from)) {
      throw new InvalidInputException("Choose a period: a from date and a to date that is not before it.");
    }
    // only classes that took place: not cancelled and already ended
    LocalDateTime now = LocalDateTime.now();
    List<FitnessClass> classes = new ArrayList<>();
    for (FitnessClass fitnessClass : fitnessClassRepository.findByDateBetweenOrderByDateAscStartTimeAsc(from, to)) {
      boolean ended = fitnessClass.getDate().atTime(fitnessClass.getEndTime()).isBefore(now);
      if (FitnessClass.SCHEDULED.equals(fitnessClass.getStatus()) && ended) {
        classes.add(fitnessClass);
      }
    }

    List<ClassTypeStatisticsDTO> statistics = new ArrayList<>();
    for (ClassType classType : classTypeRepository.findAll()) {
      int classCount = 0;
      int bookings = 0;
      int checkIns = 0;
      double fullPercentSum = 0;
      int ageSum = 0;
      int ageCount = 0;
      for (FitnessClass fitnessClass : classes) {
        if (!fitnessClass.getClassType().getClassTypeId().equals(classType.getClassTypeId())) {
          continue;
        }
        List<Booking> classBookings = bookingRepository.findByFitnessClassOrderByBookedAtAsc(fitnessClass);
        classCount++;
        bookings += classBookings.size();
        fullPercentSum += 100.0 * classBookings.size() / fitnessClass.getCapacity();
        for (Booking booking : classBookings) {
          if (checkInRepository.findByBooking(booking) != null) {
            checkIns++;
          }
          LocalDate dateOfBirth = booking.getMember().getDateOfBirth();
          if (dateOfBirth != null) {                     // the age on the day of the class
            ageSum += Period.between(dateOfBirth, fitnessClass.getDate()).getYears();
            ageCount++;
          }
        }
      }
      if (classCount > 0) {
        int attendanceRate = bookings == 0 ? 0 : (int) Math.round(100.0 * checkIns / bookings);
        int averageFullPercent = (int) Math.round(fullPercentSum / classCount);
        int averageAge = ageCount == 0 ? 0 : (int) Math.round((double) ageSum / ageCount);
        statistics.add(new ClassTypeStatisticsDTO(classType.getClassTypeId(), classType.getName(), classCount,
            bookings, checkIns, attendanceRate, averageFullPercent, averageAge));
      }
    }
    // most popular = most bookings first
    statistics.sort((a, b) -> Integer.compare(b.bookings(), a.bookings()));
    return statistics;
  }
}
