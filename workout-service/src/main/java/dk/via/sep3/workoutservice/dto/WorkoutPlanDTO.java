package dk.via.sep3.workoutservice.dto;

import java.time.LocalDateTime;
import java.util.List;

public record WorkoutPlanDTO(Integer id, Integer memberId, String memberName, Integer trainerId, String trainerName,
    String title, String goal, String notes, LocalDateTime updatedAt, List<ExerciseDTO> exercises) {
}
