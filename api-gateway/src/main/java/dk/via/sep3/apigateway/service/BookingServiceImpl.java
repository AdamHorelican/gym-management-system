package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.config.GrpcClientConfig;
import dk.via.sep3.apigateway.dto.BookingDTO;
import dk.via.sep3.apigateway.dto.WaitingListEntryDTO;
import dk.via.sep3.generated.Booking;
import dk.via.sep3.generated.BookingServiceGrpc;
import dk.via.sep3.generated.MemberBookingsRequest;
import dk.via.sep3.generated.MemberClassRequest;
import dk.via.sep3.generated.WaitingListEntry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class BookingServiceImpl implements BookingService {
  private final BookingServiceGrpc.BookingServiceBlockingStub bookingStub;

  @Autowired
  public BookingServiceImpl(BookingServiceGrpc.BookingServiceBlockingStub bookingStub) {
    this.bookingStub = bookingStub;
  }

  @Override
  public List<BookingDTO> getBookings(int memberId) {
    List<BookingDTO> bookings = new ArrayList<>();
    for (Booking booking : stub().getBookingsForMember(member(memberId)).getBookingsList()) {
      bookings.add(mapToBookingDTO(booking));
    }
    return bookings;
  }

  @Override
  public BookingDTO bookClass(int memberId, int classId) {
    return mapToBookingDTO(stub().bookClass(memberClass(memberId, classId)).getBooking());
  }

  @Override
  public void cancelBooking(int memberId, int classId) {
    stub().cancelBooking(memberClass(memberId, classId));
  }

  @Override
  public BookingDTO checkIn(int memberId, int classId) {
    return mapToBookingDTO(stub().checkIn(memberClass(memberId, classId)).getBooking());
  }

  @Override
  public List<WaitingListEntryDTO> getWaitingList(int memberId) {
    List<WaitingListEntryDTO> entries = new ArrayList<>();
    for (WaitingListEntry entry : stub().getWaitingListForMember(member(memberId)).getEntriesList()) {
      entries.add(mapToWaitingListEntryDTO(entry));
    }
    return entries;
  }

  @Override
  public WaitingListEntryDTO joinWaitingList(int memberId, int classId) {
    return mapToWaitingListEntryDTO(stub().joinWaitingList(memberClass(memberId, classId)).getEntry());
  }

  @Override
  public void leaveWaitingList(int memberId, int classId) {
    stub().leaveWaitingList(memberClass(memberId, classId));
  }

  private BookingServiceGrpc.BookingServiceBlockingStub stub() {
    return bookingStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS);
  }

  private MemberBookingsRequest member(int memberId) {
    return MemberBookingsRequest.newBuilder().setMemberId(memberId).build();
  }

  private MemberClassRequest memberClass(int memberId, int classId) {
    return MemberClassRequest.newBuilder().setMemberId(memberId).setClassId(classId).build();
  }

  static BookingDTO mapToBookingDTO(Booking b) {
    return new BookingDTO(b.getId(), b.getClassId(), b.getClassTypeName(), b.getTrainerName(), b.getDate(),
        b.getStartTime(), b.getEndTime(), b.getMemberId(), b.getMemberName(), b.getBookedAt(), b.getCheckedIn());
  }

  static WaitingListEntryDTO mapToWaitingListEntryDTO(WaitingListEntry e) {
    return new WaitingListEntryDTO(e.getId(), e.getClassId(), e.getClassTypeName(), e.getDate(), e.getStartTime(),
        e.getEndTime(), e.getMemberId(), e.getMemberName(), e.getJoinedAt(), e.getPosition());
  }
}
