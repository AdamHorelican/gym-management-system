package dk.via.sep3.apigateway.dto;

public record UpdateUserDTO(String name, String email, String phone, String dateOfBirth, String membershipEndDate) {
}
