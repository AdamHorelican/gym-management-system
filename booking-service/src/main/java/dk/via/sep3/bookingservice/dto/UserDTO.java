package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;

public record UserDTO(Integer id, String role, String name, String email, String phone, boolean active,
    LocalDate dateOfBirth, LocalDate membershipEndDate) {
}
