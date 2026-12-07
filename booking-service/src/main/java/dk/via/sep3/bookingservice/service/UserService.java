package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.CreateUserDTO;
import dk.via.sep3.bookingservice.dto.MembershipDTO;
import dk.via.sep3.bookingservice.dto.UpdateUserDTO;
import dk.via.sep3.bookingservice.dto.UserDTO;

import java.util.List;

public interface UserService {
  // check email and password; the gateway makes the login token from the answer
  UserDTO login(String email, String password);

  // create a member, trainer or admin account (only the admin does this)
  UserDTO addUser(CreateUserDTO user);

  // get all users, or only the users with one role (MEMBER, TRAINER or ADMIN)
  List<UserDTO> getAllUsers(String role);

  // get a user by id (null if missing)
  UserDTO getUserById(int id);

  // get a member by id (null if missing or not a member), used by the Workout Service
  UserDTO getMemberById(int id);

  // update name, email, phone and, for members, date of birth and membership end date
  UserDTO updateUser(int id, UpdateUserDTO user);

  // deactivate (data is kept, no login) or activate an account
  UserDTO setUserActive(int id, boolean active);

  // the membership of a member, with the classes left this week
  MembershipDTO getMembership(int memberId);

  // "Pay and extend": 1 month more (demo payment)
  MembershipDTO extendMembership(int memberId);
}
