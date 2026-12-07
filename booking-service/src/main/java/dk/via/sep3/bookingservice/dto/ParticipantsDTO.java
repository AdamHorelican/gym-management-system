package dk.via.sep3.bookingservice.dto;

import java.util.List;

public record ParticipantsDTO(List<BookingDTO> bookings, List<WaitingListEntryDTO> waitingList) {
}
