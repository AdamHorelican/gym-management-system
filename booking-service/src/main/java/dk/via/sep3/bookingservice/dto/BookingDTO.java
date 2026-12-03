package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// a booking with the class and the member, for "My bookings" and the participants list
public record BookingDTO(Integer id, Integer classId, String classTypeName, String trainerName, LocalDate date,
    LocalTime startTime, LocalTime endTime, Integer memberId, String memberName, LocalDateTime bookedAt,
    boolean checkedIn) {
}
