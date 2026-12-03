package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;
import java.time.LocalTime;

// what a trainer or admin fills in to schedule or edit a class; callerId is the logged-in user
public record SaveFitnessClassDTO(Integer callerId, Integer classTypeId, Integer trainerId, LocalDate date,
    LocalTime startTime, LocalTime endTime, Integer capacity) {
}
