package dk.via.sep3.workoutservice.dto;

public record UserInfoDTO(Integer id, String name, String email, String role, boolean active) {
}
