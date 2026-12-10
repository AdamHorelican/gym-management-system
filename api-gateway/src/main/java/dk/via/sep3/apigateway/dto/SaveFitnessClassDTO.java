package dk.via.sep3.apigateway.dto;

// trainerId is only used when an admin schedules; a trainer always schedules their own classes
public record SaveFitnessClassDTO(Integer classTypeId, Integer trainerId, String date, String startTime,
    String endTime, Integer capacity) {
}
