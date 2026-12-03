package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.BookingDTO;
import dk.via.sep3.bookingservice.dto.ParticipantsDTO;
import dk.via.sep3.bookingservice.dto.WaitingListEntryDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.generated.Booking;
import dk.via.sep3.generated.BookingListResponse;
import dk.via.sep3.generated.BookingResponse;
import dk.via.sep3.generated.BookingServiceGrpc;
import dk.via.sep3.generated.CancelBookingResponse;
import dk.via.sep3.generated.ClassParticipantsRequest;
import dk.via.sep3.generated.LeaveWaitingListResponse;
import dk.via.sep3.generated.MemberBookingsRequest;
import dk.via.sep3.generated.MemberClassRequest;
import dk.via.sep3.generated.ParticipantsResponse;
import dk.via.sep3.generated.WaitingListEntry;
import dk.via.sep3.generated.WaitingListEntryResponse;
import dk.via.sep3.generated.WaitingListResponse;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.grpc.server.service.GrpcService;

// gRPC server for bookings, waiting lists and check-in (proto/booking.proto)
@GrpcService
public class GrpcBookingServer extends BookingServiceGrpc.BookingServiceImplBase {
  private final BookingService bookingService;

  @Autowired
  public GrpcBookingServer(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  // rpc BookClass
  @Override
  public void bookClass(MemberClassRequest request, StreamObserver<BookingResponse> responseObserver) {
    try {
      BookingDTO booking = bookingService.bookClass(request.getMemberId(), request.getClassId());
      responseObserver.onNext(BookingResponse.newBuilder().setBooking(BookingMapper.toProto(booking)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc CancelBooking
  @Override
  public void cancelBooking(MemberClassRequest request, StreamObserver<CancelBookingResponse> responseObserver) {
    try {
      bookingService.cancelBooking(request.getMemberId(), request.getClassId());
      responseObserver.onNext(CancelBookingResponse.newBuilder().build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc GetBookingsForMember
  @Override
  public void getBookingsForMember(MemberBookingsRequest request,
      StreamObserver<BookingListResponse> responseObserver) {
    try {
      BookingListResponse.Builder builder = BookingListResponse.newBuilder();
      for (BookingDTO booking : bookingService.getBookingsForMember(request.getMemberId())) {
        builder.addBookings(BookingMapper.toProto(booking));
      }
      responseObserver.onNext(builder.build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc JoinWaitingList
  @Override
  public void joinWaitingList(MemberClassRequest request, StreamObserver<WaitingListEntryResponse> responseObserver) {
    try {
      WaitingListEntryDTO entry = bookingService.joinWaitingList(request.getMemberId(), request.getClassId());
      responseObserver.onNext(WaitingListEntryResponse.newBuilder().setEntry(BookingMapper.toProto(entry)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc LeaveWaitingList
  @Override
  public void leaveWaitingList(MemberClassRequest request, StreamObserver<LeaveWaitingListResponse> responseObserver) {
    try {
      bookingService.leaveWaitingList(request.getMemberId(), request.getClassId());
      responseObserver.onNext(LeaveWaitingListResponse.newBuilder().build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc GetWaitingListForMember
  @Override
  public void getWaitingListForMember(MemberBookingsRequest request,
      StreamObserver<WaitingListResponse> responseObserver) {
    try {
      WaitingListResponse.Builder builder = WaitingListResponse.newBuilder();
      for (WaitingListEntryDTO entry : bookingService.getWaitingListForMember(request.getMemberId())) {
        builder.addEntries(BookingMapper.toProto(entry));
      }
      responseObserver.onNext(builder.build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc CheckIn
  @Override
  public void checkIn(MemberClassRequest request, StreamObserver<BookingResponse> responseObserver) {
    try {
      BookingDTO booking = bookingService.checkIn(request.getMemberId(), request.getClassId());
      responseObserver.onNext(BookingResponse.newBuilder().setBooking(BookingMapper.toProto(booking)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc GetParticipants
  @Override
  public void getParticipants(ClassParticipantsRequest request, StreamObserver<ParticipantsResponse> responseObserver) {
    try {
      ParticipantsDTO participants = bookingService.getParticipants(request.getClassId());
      ParticipantsResponse.Builder builder = ParticipantsResponse.newBuilder();
      for (BookingDTO booking : participants.bookings()) {
        builder.addBookings(BookingMapper.toProto(booking));
      }
      for (WaitingListEntryDTO entry : participants.waitingList()) {
        builder.addWaitingList(BookingMapper.toProto(entry));
      }
      responseObserver.onNext(builder.build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // converts our DTOs into the generated protobuf messages (dates and times are sent as text)
  private static class BookingMapper {
    static Booking toProto(BookingDTO booking) {
      return Booking.newBuilder()
          .setId(booking.id())
          .setClassId(booking.classId())
          .setClassTypeName(booking.classTypeName())
          .setTrainerName(booking.trainerName())
          .setDate(booking.date().toString())
          .setStartTime(booking.startTime().toString())
          .setEndTime(booking.endTime().toString())
          .setMemberId(booking.memberId())
          .setMemberName(booking.memberName())
          .setBookedAt(booking.bookedAt().toString())          // "2026-12-02T19:30:12"
          .setCheckedIn(booking.checkedIn())
          .build();
    }

    static WaitingListEntry toProto(WaitingListEntryDTO entry) {
      return WaitingListEntry.newBuilder()
          .setId(entry.id())
          .setClassId(entry.classId())
          .setClassTypeName(entry.classTypeName())
          .setDate(entry.date().toString())
          .setStartTime(entry.startTime().toString())
          .setEndTime(entry.endTime().toString())
          .setMemberId(entry.memberId())
          .setMemberName(entry.memberName())
          .setJoinedAt(entry.joinedAt().toString())
          .setPosition(entry.position())
          .build();
    }
  }
}
