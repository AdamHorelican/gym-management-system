package dk.via.sep3.bookingservice.dto;

import java.util.List;

// the booked members and the waiting list of one class (for the trainer)
public record ParticipantsDTO(List<BookingDTO> bookings, List<WaitingListEntryDTO> waitingList) {
}
