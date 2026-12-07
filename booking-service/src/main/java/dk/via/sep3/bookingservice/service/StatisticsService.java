package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.ClassTypeStatisticsDTO;

import java.time.LocalDate;
import java.util.List;

public interface StatisticsService {
  // statistics per class type for the classes that took place in a period, most popular first
  List<ClassTypeStatisticsDTO> getStatistics(LocalDate from, LocalDate to);
}
