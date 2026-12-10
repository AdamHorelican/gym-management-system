package dk.via.sep3.apigateway.dto;

public record MembershipDTO(Integer memberId, String startDate, String endDate, boolean active,
    int classesUsedThisWeek, int classesLeftThisWeek) {
}
