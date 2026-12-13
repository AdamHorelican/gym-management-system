package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.config.GrpcClientConfig;
import dk.via.sep3.apigateway.dto.ClassTypeStatisticsDTO;
import dk.via.sep3.apigateway.dto.StatisticsDTO;
import dk.via.sep3.generated.ClassTypeStatistics;
import dk.via.sep3.generated.GetStatisticsRequest;
import dk.via.sep3.generated.StatisticsServiceGrpc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class StatisticsServiceImpl implements StatisticsService {
  private final StatisticsServiceGrpc.StatisticsServiceBlockingStub statisticsStub;

  @Autowired
  public StatisticsServiceImpl(StatisticsServiceGrpc.StatisticsServiceBlockingStub statisticsStub) {
    this.statisticsStub = statisticsStub;
  }

  @Override
  public StatisticsDTO getStatistics(LocalDate from, LocalDate to) {
    List<ClassTypeStatisticsDTO> classTypes = new ArrayList<>();
    for (ClassTypeStatistics s : statisticsStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS)
        .getStatistics(GetStatisticsRequest.newBuilder().setFromDate(from.toString()).setToDate(to.toString())
            .build())
        .getClassTypesList()) {
      classTypes.add(new ClassTypeStatisticsDTO(s.getClassTypeId(), s.getClassTypeName(), s.getClasses(),
          s.getBookings(), s.getCheckIns(), s.getAttendanceRate(), s.getAverageFullPercent(), s.getAverageAge()));
    }

    // the summary for the whole period; the list is already sorted with the most popular first
    int bookings = 0;
    int checkIns = 0;
    long ageSum = 0;
    for (ClassTypeStatisticsDTO s : classTypes) {
      bookings += s.bookings();
      checkIns += s.checkIns();
      ageSum += (long) s.averageAge() * s.bookings();
    }
    String mostPopular = classTypes.isEmpty() ? null : classTypes.get(0).classTypeName();
    int attendanceRate = bookings == 0 ? 0 : Math.round(100f * checkIns / bookings);
    int averageAge = bookings == 0 ? 0 : Math.round((float) ageSum / bookings);
    return new StatisticsDTO(mostPopular, bookings, attendanceRate, averageAge, classTypes);
  }
}
