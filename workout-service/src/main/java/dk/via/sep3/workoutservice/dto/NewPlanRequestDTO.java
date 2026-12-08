package dk.via.sep3.workoutservice.dto;

public record NewPlanRequestDTO(Integer memberId, String goal, String experienceLevel, Integer daysPerWeek,
    String limitations, String notes) {
}
