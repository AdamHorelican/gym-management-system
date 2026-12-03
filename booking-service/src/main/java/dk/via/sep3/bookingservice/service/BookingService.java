package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.BookingDTO;
import dk.via.sep3.bookingservice.dto.ParticipantsDTO;
import dk.via.sep3.bookingservice.dto.WaitingListEntryDTO;

import java.util.List;

public interface BookingService {
  // book a class (all booking rules are checked; never more bookings than the capacity)
  BookingDTO bookClass(int memberId, int classId);

  // cancel a booking before the class starts; the first member on the waiting list may move in
  void cancelBooking(int memberId, int classId);

  // the bookings of a member, in class order
  List<BookingDTO> getBookingsForMember(int memberId);

  // join the waiting list of a full class; the answer has the position
  WaitingListEntryDTO joinWaitingList(int memberId, int classId);

  // leave a waiting list; the members behind move up one position
  void leaveWaitingList(int memberId, int classId);

  // the waiting lists a member is on, with the positions
  List<WaitingListEntryDTO> getWaitingListForMember(int memberId);

  // self check-in, from 15 minutes before the class starts until it ends
  BookingDTO checkIn(int memberId, int classId);

  // the booked and waiting members of a class (for the trainer)
  ParticipantsDTO getParticipants(int classId);

  // move the first members on the waiting list into free places (more than 2 hours before the class)
  void moveWaitingMembersIntoClass(int classId);
}
