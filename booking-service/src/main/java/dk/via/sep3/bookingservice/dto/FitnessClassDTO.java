package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;
import java.time.LocalTime;

// a class with the names and the numbers the pages show
public record FitnessClassDTO(Integer id, Integer classTypeId, String classTypeName, Integer trainerId,
    String trainerName, LocalDate date, LocalTime startTime, LocalTime endTime, int capacity, String status,
    int booked, int freePlaces, int waiting) {
}
