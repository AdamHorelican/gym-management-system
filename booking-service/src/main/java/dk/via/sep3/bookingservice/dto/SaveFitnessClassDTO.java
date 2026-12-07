package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record SaveFitnessClassDTO(Integer callerId, Integer classTypeId, Integer trainerId, LocalDate date,
    LocalTime startTime, LocalTime endTime, Integer capacity) {
}
