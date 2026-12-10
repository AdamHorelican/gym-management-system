package dk.via.sep3.apigateway.dto;

// dateOfBirth and membershipEndDate are only set for members
public record UserDTO(Integer id, String name, String email, String role, String phone, boolean active,
    String dateOfBirth, String membershipEndDate) {
}
