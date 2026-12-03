package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;

// what the admin can change on an account (dateOfBirth and membershipEndDate are for members)
public record UpdateUserDTO(String name, String email, String phone, LocalDate dateOfBirth,
    LocalDate membershipEndDate) {
}
