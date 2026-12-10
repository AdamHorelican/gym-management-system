package dk.via.sep3.apigateway.dto;

import java.util.List;

public record WorkoutPlanDTO(Integer id, Integer memberId, String memberName, Integer trainerId, String trainerName,
    String title, String goal, String notes, String updatedAt, List<ExerciseDTO> exercises) {
}
