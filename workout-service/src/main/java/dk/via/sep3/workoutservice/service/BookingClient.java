package dk.via.sep3.workoutservice.service;

import dk.via.sep3.generated.GetAllUsersRequest;
import dk.via.sep3.generated.GetUserRequest;
import dk.via.sep3.generated.User;
import dk.via.sep3.generated.UserServiceGrpc;
import dk.via.sep3.workoutservice.dto.UserInfoDTO;
import dk.via.sep3.workoutservice.exception.NotFoundException;
import dk.via.sep3.workoutservice.exception.ServiceUnavailableException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class BookingClient {
  private static final int TIMEOUT_SECONDS = 8;   // below the gateway's 10 s, so the gateway gets the real error

  private final UserServiceGrpc.UserServiceBlockingStub userServiceStub;

  @Autowired
  public BookingClient(UserServiceGrpc.UserServiceBlockingStub userServiceStub) {
    this.userServiceStub = userServiceStub;
  }

  public UserInfoDTO getMember(int memberId) {
    try {
      User user = stub().getMember(GetUserRequest.newBuilder().setId(memberId).build()).getUser();
      return mapToUserInfo(user);
    } catch (StatusRuntimeException e) {
      throw translate(e, "Member " + memberId + " does not exist.");
    }
  }

  public UserInfoDTO getUser(int userId) {
    try {
      User user = stub().getUser(GetUserRequest.newBuilder().setId(userId).build()).getUser();
      return mapToUserInfo(user);
    } catch (StatusRuntimeException e) {
      throw translate(e, "User " + userId + " does not exist.");
    }
  }

  public List<UserInfoDTO> getActiveTrainers() {
    List<UserInfoDTO> trainers = new ArrayList<>();
    for (UserInfoDTO user : getUsers("TRAINER")) {
      if (user.active()) {
        trainers.add(user);
      }
    }
    return trainers;
  }

  public Map<Integer, String> getNames(String role) {
    Map<Integer, String> names = new HashMap<>();
    for (UserInfoDTO user : getUsers(role)) {
      names.put(user.id(), user.name());
    }
    return names;
  }

  private List<UserInfoDTO> getUsers(String role) {
    try {
      List<UserInfoDTO> users = new ArrayList<>();
      for (User user : stub().getAllUsers(GetAllUsersRequest.newBuilder().setRole(role).build()).getUsersList()) {
        users.add(mapToUserInfo(user));
      }
      return users;
    } catch (StatusRuntimeException e) {
      throw translate(e, "No users found.");
    }
  }

  // the stub with a deadline, so a call never waits forever when the Booking Service is down
  private UserServiceGrpc.UserServiceBlockingStub stub() {
    return userServiceStub.withDeadlineAfter(TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  // NOT_FOUND becomes NotFoundException, every other error means the Booking Service can not be reached
  private RuntimeException translate(StatusRuntimeException e, String notFoundMessage) {
    if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
      return new NotFoundException(notFoundMessage);
    }
    return new ServiceUnavailableException("The Booking Service can not be reached right now. Please try again later.");
  }

  private UserInfoDTO mapToUserInfo(User user) {
    return new UserInfoDTO(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getActive());
  }
}
