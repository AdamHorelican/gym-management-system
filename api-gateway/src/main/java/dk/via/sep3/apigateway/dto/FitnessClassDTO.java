package dk.via.sep3.apigateway.dto;

// myStatus and myPosition are only filled in for a member, so the page knows which button to show:
// CAN_BOOK, BOOKED, WAITING, FULL, LIMIT_REACHED, MEMBERSHIP_ENDED, STARTED or CANCELLED
public record FitnessClassDTO(Integer id, Integer classTypeId, String classTypeName, Integer trainerId,
    String trainerName, String date, String startTime, String endTime, int capacity, String status, int booked,
    int freePlaces, int waiting, String myStatus, Integer myPosition) {
}
