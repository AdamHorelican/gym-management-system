package dk.via.sep3.workoutservice.dto;

public record ExerciseDTO(Integer id, String name, Integer sets, Integer repetitions, Double weight,
    Integer restPeriod, String notes) {
}
