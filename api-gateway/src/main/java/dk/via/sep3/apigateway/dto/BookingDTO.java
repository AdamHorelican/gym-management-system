package dk.via.sep3.apigateway.dto;

public record BookingDTO(Integer id, Integer classId, String classTypeName, String trainerName, String date,
    String startTime, String endTime, Integer memberId, String memberName, String bookedAt, boolean checkedIn) {
}
