package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// a place on a waiting list; position 1 is the first in line
public record WaitingListEntryDTO(Integer id, Integer classId, String classTypeName, LocalDate date,
    LocalTime startTime, LocalTime endTime, Integer memberId, String memberName, LocalDateTime joinedAt,
    int position) {
}
