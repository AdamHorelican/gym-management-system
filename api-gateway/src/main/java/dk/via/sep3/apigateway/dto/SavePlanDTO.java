package dk.via.sep3.apigateway.dto;

import java.util.List;

public record SavePlanDTO(String title, String goal, String notes, List<ExerciseDTO> exercises) {
}
