package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;

public record UpdateUserDTO(String name, String email, String phone, LocalDate dateOfBirth,
    LocalDate membershipEndDate) {
}
