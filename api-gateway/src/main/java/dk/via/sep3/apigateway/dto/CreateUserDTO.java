package dk.via.sep3.apigateway.dto;

// password is the temporary password the admin gives; dateOfBirth and membershipEndDate are for members
public record CreateUserDTO(String role, String name, String email, String phone, String password,
    String dateOfBirth, String membershipEndDate) {
}
