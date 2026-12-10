package dk.via.sep3.apigateway.dto;

public record PlanRequestDTO(Integer id, Integer memberId, String memberName, Integer trainerId, String goal,
    String experienceLevel, int daysPerWeek, String limitations, String notes, String status, String requestedAt,
    String finishedAt) {
}
