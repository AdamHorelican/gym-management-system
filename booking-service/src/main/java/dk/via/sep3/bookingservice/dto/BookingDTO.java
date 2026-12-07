package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record BookingDTO(Integer id, Integer classId, String classTypeName, String trainerName, LocalDate date,
    LocalTime startTime, LocalTime endTime, Integer memberId, String memberName, LocalDateTime bookedAt,
    boolean checkedIn) {
}
