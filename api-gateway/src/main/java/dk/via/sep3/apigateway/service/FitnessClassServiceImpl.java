package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.config.GrpcClientConfig;
import dk.via.sep3.apigateway.dto.BookingDTO;
import dk.via.sep3.apigateway.dto.FitnessClassDTO;
import dk.via.sep3.apigateway.dto.ParticipantsDTO;
import dk.via.sep3.apigateway.dto.SaveFitnessClassDTO;
import dk.via.sep3.apigateway.dto.WaitingListEntryDTO;
import dk.via.sep3.apigateway.security.CurrentUser;
import dk.via.sep3.generated.Booking;
import dk.via.sep3.generated.BookingServiceGrpc;
import dk.via.sep3.generated.CancelFitnessClassRequest;
import dk.via.sep3.generated.ClassParticipantsRequest;
import dk.via.sep3.generated.FitnessClass;
import dk.via.sep3.generated.FitnessClassServiceGrpc;
import dk.via.sep3.generated.GetFitnessClassRequest;
import dk.via.sep3.generated.GetFitnessClassesByTrainerRequest;
import dk.via.sep3.generated.GetFitnessClassesRequest;
import dk.via.sep3.generated.GetUserRequest;
import dk.via.sep3.generated.MemberBookingsRequest;
import dk.via.sep3.generated.Membership;
import dk.via.sep3.generated.ParticipantsResponse;
import dk.via.sep3.generated.SaveFitnessClassRequest;
import dk.via.sep3.generated.UserServiceGrpc;
import dk.via.sep3.generated.WaitingListEntry;
import io.grpc.Status;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
public class FitnessClassServiceImpl implements FitnessClassService {
  private static final String MEMBER = "MEMBER";
  private static final String TRAINER = "TRAINER";

  private final FitnessClassServiceGrpc.FitnessClassServiceBlockingStub classStub;
  private final BookingServiceGrpc.BookingServiceBlockingStub bookingStub;
  private final UserServiceGrpc.UserServiceBlockingStub userStub;

  @Autowired
  public FitnessClassServiceImpl(FitnessClassServiceGrpc.FitnessClassServiceBlockingStub classStub,
      BookingServiceGrpc.BookingServiceBlockingStub bookingStub, UserServiceGrpc.UserServiceBlockingStub userStub) {
    this.classStub = classStub;
    this.bookingStub = bookingStub;
    this.userStub = userStub;
  }

  @Override
  public List<FitnessClassDTO> getClasses(LocalDate from, LocalDate to, Integer classTypeId, Integer trainerId,
      String status, CurrentUser user) {
    List<FitnessClass> classes = new ArrayList<>();
    for (FitnessClass c : classStub().getFitnessClasses(GetFitnessClassesRequest.newBuilder()
        .setFromDate(from.toString()).setToDate(to.toString()).build()).getFitnessClassesList()) {
      boolean typeOk = classTypeId == null || c.getClassTypeId() == classTypeId;
      boolean trainerOk = trainerId == null || c.getTrainerId() == trainerId;
      boolean statusOk = status == null || status.isBlank() || status.equalsIgnoreCase(statusOf(c));
      if (typeOk && trainerOk && statusOk) {
        classes.add(c);
      }
    }
    return mapAll(classes, user);
  }

  @Override
  public FitnessClassDTO getClass(int id, CurrentUser user) {
    return mapAll(List.of(findClass(id)), user).get(0);
  }

  @Override
  public List<FitnessClassDTO> getClassesOfTrainer(int trainerId) {
    return mapAll(classStub().getFitnessClassesByTrainer(GetFitnessClassesByTrainerRequest.newBuilder()
        .setTrainerId(trainerId).build()).getFitnessClassesList(), null);
  }

  @Override
  public FitnessClassDTO addClass(SaveFitnessClassDTO dto, CurrentUser user) {
    return mapToDTO(classStub().addFitnessClass(toRequest(0, dto, user)).getFitnessClass(), null, null);
  }

  @Override
  public FitnessClassDTO updateClass(int id, SaveFitnessClassDTO dto, CurrentUser user) {
    return mapToDTO(classStub().updateFitnessClass(toRequest(id, dto, user)).getFitnessClass(), null, null);
  }

  @Override
  public FitnessClassDTO cancelClass(int id, CurrentUser user) {
    return mapToDTO(classStub().cancelFitnessClass(CancelFitnessClassRequest.newBuilder()
        .setCallerId(user.userId()).setId(id).build()).getFitnessClass(), null, null);
  }

  @Override
  public ParticipantsDTO getParticipants(int classId, CurrentUser user) {
    // the Booking Service does not check who asks, so the gateway checks that a trainer asks for their own class
    FitnessClass c = findClass(classId);
    if (TRAINER.equals(user.role()) && c.getTrainerId() != user.userId()) {
      throw Status.PERMISSION_DENIED.withDescription("A trainer can only see the participants of their own classes.")
          .asRuntimeException();
    }
    ParticipantsResponse response = bookingStub().getParticipants(ClassParticipantsRequest.newBuilder()
        .setClassId(classId).build());
    List<BookingDTO> bookings = new ArrayList<>();
    for (Booking b : response.getBookingsList()) {
      bookings.add(BookingServiceImpl.mapToBookingDTO(b));
    }
    List<WaitingListEntryDTO> waitingList = new ArrayList<>();
    for (WaitingListEntry e : response.getWaitingListList()) {
      waitingList.add(BookingServiceImpl.mapToWaitingListEntryDTO(e));
    }
    return new ParticipantsDTO(bookings, waitingList);
  }

  // for a member: asks the Booking Service once for the member's bookings, waiting lists and membership,
  // then gives every class the status that decides the button on the page
  private List<FitnessClassDTO> mapAll(List<FitnessClass> classes, CurrentUser user) {
    List<FitnessClassDTO> result = new ArrayList<>();
    if (user == null || !MEMBER.equals(user.role())) {
      for (FitnessClass c : classes) {
        result.add(mapToDTO(c, null, null));
      }
      return result;
    }

    MemberBookingsRequest member = MemberBookingsRequest.newBuilder().setMemberId(user.userId()).build();
    Set<Integer> booked = new HashSet<>();
    Map<LocalDate, Integer> bookedPerWeek = new HashMap<>();
    for (Booking b : bookingStub().getBookingsForMember(member).getBookingsList()) {
      booked.add(b.getClassId());
      bookedPerWeek.merge(monday(LocalDate.parse(b.getDate())), 1, Integer::sum);
    }
    Map<Integer, Integer> waitingPosition = new HashMap<>();
    for (WaitingListEntry e : bookingStub().getWaitingListForMember(member).getEntriesList()) {
      waitingPosition.put(e.getClassId(), e.getPosition());
    }
    Membership membership = userStub().getMembership(GetUserRequest.newBuilder().setId(user.userId()).build())
        .getMembership();
    int weeklyLimit = membership.getClassesUsedThisWeek() + membership.getClassesLeftThisWeek();

    for (FitnessClass c : classes) {
      String myStatus;
      Integer myPosition = null;
      if ("CANCELLED".equals(c.getStatus())) {
        myStatus = "CANCELLED";
      } else if (booked.contains(c.getId())) {
        myStatus = "BOOKED";
      } else if (waitingPosition.containsKey(c.getId())) {
        myStatus = "WAITING";
        myPosition = waitingPosition.get(c.getId());
      } else if (!LocalDate.parse(c.getDate()).atTime(LocalTime.parse(c.getStartTime()))
          .isAfter(LocalDateTime.now())) {
        myStatus = "STARTED";
      } else if (!membership.getActive()) {
        myStatus = "MEMBERSHIP_ENDED";
      } else if (bookedPerWeek.getOrDefault(monday(LocalDate.parse(c.getDate())), 0) >= weeklyLimit) {
        myStatus = "LIMIT_REACHED";
      } else if (c.getFreePlaces() == 0) {
        myStatus = "FULL";
      } else {
        myStatus = "CAN_BOOK";
      }
      result.add(mapToDTO(c, myStatus, myPosition));
    }
    return result;
  }

  private FitnessClass findClass(int id) {
    return classStub().getFitnessClass(GetFitnessClassRequest.newBuilder().setId(id).build()).getFitnessClass();
  }

  private SaveFitnessClassRequest toRequest(int id, SaveFitnessClassDTO dto, CurrentUser user) {
    return SaveFitnessClassRequest.newBuilder()
        .setCallerId(user.userId())
        .setId(id)
        .setClassTypeId(dto.classTypeId() == null ? 0 : dto.classTypeId())
        .setTrainerId(dto.trainerId() == null ? 0 : dto.trainerId())
        .setDate(text(dto.date()))
        .setStartTime(text(dto.startTime()))
        .setEndTime(text(dto.endTime()))
        .setCapacity(dto.capacity() == null ? 0 : dto.capacity())
        .build();
  }

  // the Booking Service stores SCHEDULED or CANCELLED; the pages also show OPEN and FULL
  private String statusOf(FitnessClass c) {
    if ("CANCELLED".equals(c.getStatus())) {
      return "CANCELLED";
    }
    return c.getFreePlaces() == 0 ? "FULL" : "OPEN";
  }

  private LocalDate monday(LocalDate date) {
    return date.with(DayOfWeek.MONDAY);
  }

  private String text(String value) {
    return value == null ? "" : value;
  }

  private FitnessClassServiceGrpc.FitnessClassServiceBlockingStub classStub() {
    return classStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS);
  }

  private BookingServiceGrpc.BookingServiceBlockingStub bookingStub() {
    return bookingStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS);
  }

  private UserServiceGrpc.UserServiceBlockingStub userStub() {
    return userStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS);
  }

  private FitnessClassDTO mapToDTO(FitnessClass c, String myStatus, Integer myPosition) {
    return new FitnessClassDTO(c.getId(), c.getClassTypeId(), c.getClassTypeName(), c.getTrainerId(),
        c.getTrainerName(), c.getDate(), c.getStartTime(), c.getEndTime(), c.getCapacity(), statusOf(c),
        c.getBooked(), c.getFreePlaces(), c.getWaiting(), myStatus, myPosition);
  }
}
