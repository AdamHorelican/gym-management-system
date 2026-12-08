package dk.via.sep3.workoutservice.dto;

import java.time.LocalDateTime;

public record PlanRequestDTO(Integer id, Integer memberId, String memberName, Integer trainerId, String goal,
    String experienceLevel, int daysPerWeek, String limitations, String notes, String status,
    LocalDateTime requestedAt, LocalDateTime finishedAt) {
}
