package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.CreateUserDTO;
import dk.via.sep3.bookingservice.dto.MembershipDTO;
import dk.via.sep3.bookingservice.dto.UpdateUserDTO;
import dk.via.sep3.bookingservice.dto.UserDTO;
import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.generated.AddUserRequest;
import dk.via.sep3.generated.GetAllUsersRequest;
import dk.via.sep3.generated.GetUserRequest;
import dk.via.sep3.generated.LoginRequest;
import dk.via.sep3.generated.Membership;
import dk.via.sep3.generated.MembershipResponse;
import dk.via.sep3.generated.SetUserActiveRequest;
import dk.via.sep3.generated.UpdateUserRequest;
import dk.via.sep3.generated.User;
import dk.via.sep3.generated.UserListResponse;
import dk.via.sep3.generated.UserResponse;
import dk.via.sep3.generated.UserServiceGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.grpc.server.service.GrpcService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

// gRPC server for users, login and memberships (proto/user.proto)
@GrpcService
public class GrpcUserServer extends UserServiceGrpc.UserServiceImplBase {
  private final UserService userService;

  @Autowired
  public GrpcUserServer(UserService userService) {
    this.userService = userService;
  }

  // rpc AddUser
  @Override
  public void addUser(AddUserRequest request, StreamObserver<UserResponse> responseObserver) {
    try {
      CreateUserDTO user = new CreateUserDTO(request.getRole(), request.getName(), request.getEmail(),
          request.getPhone(), request.getPassword(), UserMapper.toDate(request.getDateOfBirth()),
          UserMapper.toDate(request.getMembershipEndDate()));
      UserDTO created = userService.addUser(user);                                       // 1. call service
      responseObserver.onNext(UserResponse.newBuilder().setUser(UserMapper.toProto(created)).build()); // 2. send
      responseObserver.onCompleted();                                                    // 3. finish
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc GetAllUsers
  @Override
  public void getAllUsers(GetAllUsersRequest request, StreamObserver<UserListResponse> responseObserver) {
    UserListResponse.Builder builder = UserListResponse.newBuilder();
    for (UserDTO user : userService.getAllUsers(request.getRole())) {
      builder.addUsers(UserMapper.toProto(user));
    }
    responseObserver.onNext(builder.build());
    responseObserver.onCompleted();
  }

  // rpc GetUser
  @Override
  public void getUser(GetUserRequest request, StreamObserver<UserResponse> responseObserver) {
    UserDTO user = userService.getUserById(request.getId());
    if (user == null) {
      responseObserver.onError(Status.NOT_FOUND
          .withDescription("User " + request.getId() + " does not exist.").asRuntimeException());
      return;
    }
    responseObserver.onNext(UserResponse.newBuilder().setUser(UserMapper.toProto(user)).build());
    responseObserver.onCompleted();
  }

  // rpc GetMember (the Workout Service asks for member info)
  @Override
  public void getMember(GetUserRequest request, StreamObserver<UserResponse> responseObserver) {
    UserDTO member = userService.getMemberById(request.getId());
    if (member == null) {
      responseObserver.onError(Status.NOT_FOUND
          .withDescription("Member " + request.getId() + " does not exist.").asRuntimeException());
      return;
    }
    responseObserver.onNext(UserResponse.newBuilder().setUser(UserMapper.toProto(member)).build());
    responseObserver.onCompleted();
  }

  // rpc UpdateUser
  @Override
  public void updateUser(UpdateUserRequest request, StreamObserver<UserResponse> responseObserver) {
    try {
      UpdateUserDTO changes = new UpdateUserDTO(request.getName(), request.getEmail(), request.getPhone(),
          UserMapper.toDate(request.getDateOfBirth()), UserMapper.toDate(request.getMembershipEndDate()));
      UserDTO user = userService.updateUser(request.getId(), changes);
      responseObserver.onNext(UserResponse.newBuilder().setUser(UserMapper.toProto(user)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc SetUserActive
  @Override
  public void setUserActive(SetUserActiveRequest request, StreamObserver<UserResponse> responseObserver) {
    try {
      UserDTO user = userService.setUserActive(request.getId(), request.getActive());
      responseObserver.onNext(UserResponse.newBuilder().setUser(UserMapper.toProto(user)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc Login
  @Override
  public void login(LoginRequest request, StreamObserver<UserResponse> responseObserver) {
    try {
      UserDTO user = userService.login(request.getEmail(), request.getPassword());
      responseObserver.onNext(UserResponse.newBuilder().setUser(UserMapper.toProto(user)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc GetMembership
  @Override
  public void getMembership(GetUserRequest request, StreamObserver<MembershipResponse> responseObserver) {
    try {
      MembershipDTO membership = userService.getMembership(request.getId());
      responseObserver.onNext(MembershipResponse.newBuilder()
          .setMembership(UserMapper.toProto(membership)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // rpc ExtendMembership
  @Override
  public void extendMembership(GetUserRequest request, StreamObserver<MembershipResponse> responseObserver) {
    try {
      MembershipDTO membership = userService.extendMembership(request.getId());
      responseObserver.onNext(MembershipResponse.newBuilder()
          .setMembership(UserMapper.toProto(membership)).build());
      responseObserver.onCompleted();
    } catch (GymException e) {
      responseObserver.onError(e.getGrpcStatus().withDescription(e.getMessage()).asRuntimeException());
    }
  }

  // converts our DTOs into the generated protobuf messages and back (protobuf does not accept null)
  private static class UserMapper {
    static User toProto(UserDTO user) {
      return User.newBuilder()
          .setId(user.id())
          .setName(text(user.name()))
          .setEmail(text(user.email()))
          .setRole(text(user.role()))
          .setPhone(text(user.phone()))
          .setActive(user.active())
          .setDateOfBirth(text(user.dateOfBirth()))
          .setMembershipEndDate(text(user.membershipEndDate()))
          .build();
    }

    static Membership toProto(MembershipDTO membership) {
      return Membership.newBuilder()
          .setMemberId(membership.memberId())
          .setStartDate(text(membership.startDate()))
          .setEndDate(text(membership.endDate()))
          .setActive(membership.active())
          .setClassesUsedThisWeek(membership.classesUsedThisWeek())
          .setClassesLeftThisWeek(membership.classesLeftThisWeek())
          .build();
    }

    // "2026-12-07" -> LocalDate, "" -> null
    static LocalDate toDate(String text) {
      if (text.isBlank()) {
        return null;
      }
      try {
        return LocalDate.parse(text.trim());
      } catch (DateTimeParseException e) {
        throw new InvalidInputException("Dates must look like 2026-12-07, not " + text + ".");
      }
    }

    // null -> "", a date -> "2026-12-07"
    static String text(Object value) {
      return value == null ? "" : value.toString();
    }
  }
}
