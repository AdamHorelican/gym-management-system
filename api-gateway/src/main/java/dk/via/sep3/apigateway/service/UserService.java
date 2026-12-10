package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.dto.CreateUserDTO;
import dk.via.sep3.apigateway.dto.MembershipDTO;
import dk.via.sep3.apigateway.dto.UpdateUserDTO;
import dk.via.sep3.apigateway.dto.UserDTO;

import java.util.List;

public interface UserService {
  // role is MEMBER, TRAINER, ADMIN or empty for all; search is part of the name or email
  List<UserDTO> getAllUsers(String role, String search);

  UserDTO getUser(int id);

  UserDTO addUser(CreateUserDTO user);

  UserDTO updateUser(int id, UpdateUserDTO user);

  UserDTO setUserActive(int id, boolean active);

  MembershipDTO getMembership(int memberId);

  MembershipDTO extendMembership(int memberId);
}
