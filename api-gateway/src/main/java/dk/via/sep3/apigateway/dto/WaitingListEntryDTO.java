package dk.via.sep3.apigateway.dto;

public record WaitingListEntryDTO(Integer id, Integer classId, String classTypeName, String date, String startTime,
    String endTime, Integer memberId, String memberName, String joinedAt, int position) {
}
