package dk.via.sep3.workoutservice.dto;

import java.util.List;

public record SavePlanDTO(Integer callerId, String callerRole, String title, String goal, String notes,
    List<ExerciseDTO> exercises) {
}
