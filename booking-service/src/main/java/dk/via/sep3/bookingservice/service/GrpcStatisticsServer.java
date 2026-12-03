package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.ClassTypeStatisticsDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.generated.ClassTypeStatistics;
import dk.via.sep3.generated.GetStatisticsRequest;
import dk.via.sep3.generated.StatisticsResponse;
import dk.via.sep3.generated.StatisticsServiceGrpc;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.grpc.server.service.GrpcService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

// gRPC server for the statistics (proto/statistics.proto)
@GrpcService
public class GrpcStatisticsServer extends StatisticsServiceGrpc.StatisticsServiceImplBase {
  private final StatisticsService statisticsService;

  @Autowired
  public GrpcStatisticsServer(StatisticsService statisticsService) {
    this.statisticsService = statisticsService;
  }

  // rpc GetStatistics
  @Override
  public void getStatistics(GetStatisticsRequest request, StreamObserver<StatisticsResponse> responseObserver) {
    try {
      StatisticsResponse.Builder builder = StatisticsResponse.newBuilder();
      for (ClassTypeStatisticsDTO statistics : statisticsService.getStatistics(
          StatisticsMapper.toDate(request.getFromDate()), StatisticsMapper.toDate(request.getToDate()))) {
        builder.addClassTypes(StatisticsMapper.toProto(statistics));
      }
      responseObserver.onNext(builder.build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // converts our DTO into the generated protobuf message
  private static class StatisticsMapper {
    static ClassTypeStatistics toProto(ClassTypeStatisticsDTO statistics) {
      return ClassTypeStatistics.newBuilder()
          .setClassTypeId(statistics.classTypeId())
          .setClassTypeName(statistics.classTypeName())
          .setClasses(statistics.classes())
          .setBookings(statistics.bookings())
          .setCheckIns(statistics.checkIns())
          .setAttendanceRate(statistics.attendanceRate())
          .setAverageFullPercent(statistics.averageFullPercent())
          .setAverageAge(statistics.averageAge())
          .build();
    }

    // "2026-11-01" -> LocalDate, "" -> null
    static LocalDate toDate(String text) {
      if (text.isBlank()) {
        return null;
      }
      try {
        return LocalDate.parse(text.trim());
      } catch (DateTimeParseException e) {
        throw new InvalidInputException("Dates must look like 2026-11-01, not " + text + ".");
      }
    }
  }
}
