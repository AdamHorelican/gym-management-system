package dk.via.sep3.apigateway.dto;

import java.util.List;

public record ParticipantsDTO(List<BookingDTO> bookings, List<WaitingListEntryDTO> waitingList) {
}
