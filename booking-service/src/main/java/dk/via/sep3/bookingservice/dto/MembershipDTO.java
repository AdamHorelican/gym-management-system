package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;

public record MembershipDTO(Integer memberId, LocalDate startDate, LocalDate endDate, boolean active,
    int classesUsedThisWeek, int classesLeftThisWeek) {
}
