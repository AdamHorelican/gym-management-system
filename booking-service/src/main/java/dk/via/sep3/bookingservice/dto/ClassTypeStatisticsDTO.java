package dk.via.sep3.bookingservice.dto;

// statistics for one class type in a period
public record ClassTypeStatisticsDTO(Integer classTypeId, String classTypeName, int classes, int bookings,
    int checkIns, int attendanceRate, int averageFullPercent, int averageAge) {
}
