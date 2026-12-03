package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;

// what the admin fills in to create an account (dateOfBirth and membershipEndDate are for members)
public record CreateUserDTO(String role, String name, String email, String phone, String password,
    LocalDate dateOfBirth, LocalDate membershipEndDate) {
}
