package dk.via.sep3.apigateway.dto;

// weight in kg and restPeriod in seconds can be left out
public record ExerciseDTO(Integer id, String name, Integer sets, Integer repetitions, Double weight,
    Integer restPeriod, String notes) {
}
