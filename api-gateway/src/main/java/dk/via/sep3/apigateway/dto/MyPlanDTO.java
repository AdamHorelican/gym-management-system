package dk.via.sep3.apigateway.dto;

// plan is null if the member has no plan yet; canRequestFrom is null if a new plan can be requested now
public record MyPlanDTO(WorkoutPlanDTO plan, boolean hasWaitingRequest, String canRequestFrom) {
}
