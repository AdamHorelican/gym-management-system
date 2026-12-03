package dk.via.sep3.bookingservice.dto;

import java.time.LocalDate;

// the membership page: end date and how many classes are left this week
public record MembershipDTO(Integer memberId, LocalDate startDate, LocalDate endDate, boolean active,
    int classesUsedThisWeek, int classesLeftThisWeek) {
}
