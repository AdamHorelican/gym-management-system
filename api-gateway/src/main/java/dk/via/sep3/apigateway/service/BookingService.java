package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.dto.BookingDTO;
import dk.via.sep3.apigateway.dto.WaitingListEntryDTO;

import java.util.List;

public interface BookingService {
  List<BookingDTO> getBookings(int memberId);

  BookingDTO bookClass(int memberId, int classId);

  void cancelBooking(int memberId, int classId);

  BookingDTO checkIn(int memberId, int classId);

  List<WaitingListEntryDTO> getWaitingList(int memberId);

  WaitingListEntryDTO joinWaitingList(int memberId, int classId);

  void leaveWaitingList(int memberId, int classId);
}
