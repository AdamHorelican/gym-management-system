package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.config.GrpcClientConfig;
import dk.via.sep3.apigateway.dto.CreateUserDTO;
import dk.via.sep3.apigateway.dto.MembershipDTO;
import dk.via.sep3.apigateway.dto.UpdateUserDTO;
import dk.via.sep3.apigateway.dto.UserDTO;
import dk.via.sep3.generated.AddUserRequest;
import dk.via.sep3.generated.GetAllUsersRequest;
import dk.via.sep3.generated.GetUserRequest;
import dk.via.sep3.generated.Membership;
import dk.via.sep3.generated.SetUserActiveRequest;
import dk.via.sep3.generated.UpdateUserRequest;
import dk.via.sep3.generated.User;
import dk.via.sep3.generated.UserServiceGrpc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class UserServiceImpl implements UserService {
  private final UserServiceGrpc.UserServiceBlockingStub userStub;

  @Autowired
  public UserServiceImpl(UserServiceGrpc.UserServiceBlockingStub userStub) {
    this.userStub = userStub;
  }

  @Override
  public List<UserDTO> getAllUsers(String role, String search) {
    List<UserDTO> users = new ArrayList<>();
    for (User user : stub().getAllUsers(GetAllUsersRequest.newBuilder().setRole(text(role)).build()).getUsersList()) {
      String s = search == null ? "" : search.trim().toLowerCase();
      if (s.isEmpty() || user.getName().toLowerCase().contains(s) || user.getEmail().toLowerCase().contains(s)) {
        users.add(mapToUserDTO(user));
      }
    }
    return users;
  }

  @Override
  public UserDTO getUser(int id) {
    return mapToUserDTO(stub().getUser(GetUserRequest.newBuilder().setId(id).build()).getUser());
  }

  @Override
  public UserDTO addUser(CreateUserDTO user) {
    AddUserRequest request = AddUserRequest.newBuilder()
        .setRole(text(user.role()))
        .setName(text(user.name()))
        .setEmail(text(user.email()))
        .setPhone(text(user.phone()))
        .setPassword(text(user.password()))
        .setDateOfBirth(text(user.dateOfBirth()))
        .setMembershipEndDate(text(user.membershipEndDate()))
        .build();
    return mapToUserDTO(stub().addUser(request).getUser());
  }

  @Override
  public UserDTO updateUser(int id, UpdateUserDTO user) {
    UpdateUserRequest request = UpdateUserRequest.newBuilder()
        .setId(id)
        .setName(text(user.name()))
        .setEmail(text(user.email()))
        .setPhone(text(user.phone()))
        .setDateOfBirth(text(user.dateOfBirth()))
        .setMembershipEndDate(text(user.membershipEndDate()))
        .build();
    return mapToUserDTO(stub().updateUser(request).getUser());
  }

  @Override
  public UserDTO setUserActive(int id, boolean active) {
    return mapToUserDTO(stub().setUserActive(
        SetUserActiveRequest.newBuilder().setId(id).setActive(active).build()).getUser());
  }

  @Override
  public MembershipDTO getMembership(int memberId) {
    return mapToMembershipDTO(stub().getMembership(GetUserRequest.newBuilder().setId(memberId).build())
        .getMembership());
  }

  @Override
  public MembershipDTO extendMembership(int memberId) {
    return mapToMembershipDTO(stub().extendMembership(GetUserRequest.newBuilder().setId(memberId).build())
        .getMembership());
  }

  private UserServiceGrpc.UserServiceBlockingStub stub() {
    return userStub.withDeadlineAfter(GrpcClientConfig.DEADLINE_SECONDS, TimeUnit.SECONDS);
  }

  // protobuf does not accept null
  private String text(String value) {
    return value == null ? "" : value;
  }

  private String orNull(String value) {
    return value.isEmpty() ? null : value;
  }

  private UserDTO mapToUserDTO(User user) {
    return new UserDTO(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getPhone(),
        user.getActive(), orNull(user.getDateOfBirth()), orNull(user.getMembershipEndDate()));
  }

  private MembershipDTO mapToMembershipDTO(Membership m) {
    return new MembershipDTO(m.getMemberId(), m.getStartDate(), m.getEndDate(), m.getActive(),
        m.getClassesUsedThisWeek(), m.getClassesLeftThisWeek());
  }
}
