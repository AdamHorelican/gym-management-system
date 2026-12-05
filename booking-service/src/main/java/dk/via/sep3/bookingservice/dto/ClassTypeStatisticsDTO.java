package dk.via.sep3.bookingservice.dto;

public record ClassTypeStatisticsDTO(Integer classTypeId, String classTypeName, int classes, int bookings,
    int checkIns, int attendanceRate, int averageFullPercent, int averageAge) {
}
