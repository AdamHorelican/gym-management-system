package dk.via.sep3.apigateway.dto;

public record NewPlanRequestDTO(String goal, String experienceLevel, Integer daysPerWeek, String limitations,
    String notes) {
}
