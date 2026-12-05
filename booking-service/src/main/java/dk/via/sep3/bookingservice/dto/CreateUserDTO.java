package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;

public record CreateUserDTO(String role, String name, String email, String phone, String password,
    LocalDate dateOfBirth, LocalDate membershipEndDate) {
}
