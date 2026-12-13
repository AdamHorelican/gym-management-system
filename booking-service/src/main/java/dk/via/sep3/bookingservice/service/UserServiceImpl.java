package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.CreateUserDTO;
import dk.via.sep3.bookingservice.dto.MembershipDTO;
import dk.via.sep3.bookingservice.dto.UpdateUserDTO;
import dk.via.sep3.bookingservice.dto.UserDTO;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.bookingservice.exception.LoginFailedException;
import dk.via.sep3.bookingservice.exception.NotFoundException;
import dk.via.sep3.bookingservice.exception.RuleViolationException;
import dk.via.sep3.bookingservice.model.Admin;
import dk.via.sep3.bookingservice.model.Member;
import dk.via.sep3.bookingservice.model.Membership;
import dk.via.sep3.bookingservice.model.Trainer;
import dk.via.sep3.bookingservice.model.User;
import dk.via.sep3.bookingservice.repository.BookingRepository;
import dk.via.sep3.bookingservice.repository.MembershipRepository;
import dk.via.sep3.bookingservice.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {
  private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

  private final UserRepository userRepository;
  private final MembershipRepository membershipRepository;
  private final BookingRepository bookingRepository;

  @Autowired
  public UserServiceImpl(UserRepository userRepository, MembershipRepository membershipRepository,
      BookingRepository bookingRepository) {
    this.userRepository = userRepository;
    this.membershipRepository = membershipRepository;
    this.bookingRepository = bookingRepository;
  }

  @Override
  public UserDTO login(String email, String password) {
    User user = isBlank(email) ? null : userRepository.findByEmail(email.trim().toLowerCase());
    if (user == null || !PasswordHasher.matches(password, user.getPasswordHash())) {
      throw new LoginFailedException("Wrong email or password.");
    }
    if (!user.isActive()) {
      throw new LoginFailedException("This account is deactivated.");
    }
    return mapToUserDTO(user);
  }

  @Override
  @Transactional
  public UserDTO addUser(CreateUserDTO dto) {
    String role = isBlank(dto.role()) ? "MEMBER" : dto.role().trim().toUpperCase();
    checkNameAndEmail(dto.name(), dto.email(), null);
    if (isBlank(dto.password())) {
      throw new InvalidInputException("Give the new user a temporary password.");
    }
    String name = dto.name().trim();
    String email = dto.email().trim().toLowerCase();
    String phone = dto.phone() == null ? "" : dto.phone().trim();
    String passwordHash = PasswordHasher.hash(dto.password());   // only the hash is saved

    User user;
    if (role.equals("MEMBER")) {
      // a member account is only created after the person has paid, so it always has a membership
      if (dto.membershipEndDate() == null) {
        throw new InvalidInputException("A member needs a membership end date.");
      }
      if (dto.membershipEndDate().isBefore(LocalDate.now())) {
        throw new InvalidInputException("The membership end date can not be in the past.");
      }
      checkDateOfBirth(dto.dateOfBirth());
      user = new Member(null, name, email, phone, passwordHash, true, dto.dateOfBirth());
    } else if (role.equals("TRAINER")) {
      user = new Trainer(null, name, email, phone, passwordHash, true);
    } else if (role.equals("ADMIN")) {
      user = new Admin(null, name, email, phone, passwordHash, true);
    } else {
      throw new InvalidInputException("The role must be MEMBER, TRAINER or ADMIN.");
    }

    user = userRepository.save(user);
    if (user instanceof Member member) {
      membershipRepository.save(new Membership(null, member, LocalDate.now(), dto.membershipEndDate()));
    }
    log.info("Added {}", user);
    return mapToUserDTO(user);
  }

  @Override
  public List<UserDTO> getAllUsers(String role) {
    Map<Integer, LocalDate> membershipEnds = new HashMap<>();
    for (Membership membership : membershipRepository.findAllWithMember()) {
      membershipEnds.put(membership.getMember().getUserId(), membership.getEndDate());
    }

    List<UserDTO> users = new ArrayList<>();
    for (User user : userRepository.findAll(Sort.by("name"))) {
      if (isBlank(role) || user.getRole().equalsIgnoreCase(role.trim())) {
        users.add(mapToUserDTO(user, membershipEnds.get(user.getUserId())));
      }
    }
    return users;
  }

  @Override
  public UserDTO getUserById(int id) {
    User user = userRepository.findById(id).orElse(null);
    if (user == null) {
      return null;
    }
    return mapToUserDTO(user);
  }

  @Override
  public UserDTO getMemberById(int id) {
    User user = userRepository.findById(id).orElse(null);
    if (!(user instanceof Member)) {
      return null;
    }
    return mapToUserDTO(user);
  }

  @Override
  @Transactional
  public UserDTO updateUser(int id, UpdateUserDTO dto) {
    User user = findUser(id);
    checkNameAndEmail(dto.name(), dto.email(), user.getUserId());
    user.setName(dto.name().trim());
    user.setEmail(dto.email().trim().toLowerCase());
    user.setPhone(dto.phone() == null ? "" : dto.phone().trim());

    if (user instanceof Member member) {
      checkDateOfBirth(dto.dateOfBirth());
      member.setDateOfBirth(dto.dateOfBirth());
      Membership membership = membershipRepository.findByMember(member);
      if (dto.membershipEndDate() != null && membership != null) {
        membership.setEndDate(dto.membershipEndDate());
        membershipRepository.save(membership);
      }
    }
    userRepository.save(user);
    log.info("Updated {}", user);
    return mapToUserDTO(user);
  }

  @Override
  @Transactional
  public UserDTO setUserActive(int id, boolean active) {
    User user = findUser(id);
    user.setActive(active);
    userRepository.save(user);
    log.info("{} is now {}", user, active ? "active" : "deactivated");
    return mapToUserDTO(user);
  }

  @Override
  public MembershipDTO getMembership(int memberId) {
    return mapToMembershipDTO(findMembership(memberId));
  }

  @Override
  @Transactional
  public MembershipDTO extendMembership(int memberId) {
    Membership membership = findMembership(memberId);
    LocalDate today = LocalDate.now();
    LocalDate from = membership.getEndDate().isBefore(today) ? today : membership.getEndDate();
    membership.setEndDate(from.plusMonths(1));
    membershipRepository.save(membership);
    log.info("Extended {}", membership);
    return mapToMembershipDTO(membership);
  }

  // the user with this id, or NotFoundException
  private User findUser(int id) {
    User user = userRepository.findById(id).orElse(null);
    if (user == null) {
      throw new NotFoundException("User " + id + " does not exist.");
    }
    return user;
  }

  // the member with this id, or NotFoundException
  private Member findMember(int id) {
    User user = userRepository.findById(id).orElse(null);
    if (!(user instanceof Member member)) {
      throw new NotFoundException("Member " + id + " does not exist.");
    }
    return member;
  }

  // the membership of a member, or NotFoundException
  private Membership findMembership(int memberId) {
    Membership membership = membershipRepository.findByMember(findMember(memberId));
    if (membership == null) {
      throw new NotFoundException("Member " + memberId + " has no membership.");
    }
    return membership;
  }

  // name and a valid email are required, and no other account (than userId) may use the email
  private void checkNameAndEmail(String name, String email, Integer userId) {
    if (isBlank(name) || isBlank(email)) {
      throw new InvalidInputException("Name and email are required.");
    }
    if (!email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
      throw new InvalidInputException("Enter a valid email address.");
    }
    User sameEmail = userRepository.findByEmail(email.trim().toLowerCase());
    if (sameEmail != null && !sameEmail.getUserId().equals(userId)) {
      throw new RuleViolationException("Another account already uses " + email.trim() + ".");
    }
  }

  private void checkDateOfBirth(LocalDate dateOfBirth) {
    if (dateOfBirth != null && dateOfBirth.isAfter(LocalDate.now())) {
      throw new InvalidInputException("The date of birth can not be in the future.");
    }
  }

  private boolean isBlank(String text) {
    return text == null || text.isBlank();
  }

  private UserDTO mapToUserDTO(User user) {
    LocalDate membershipEndDate = null;
    if (user instanceof Member member) {
      Membership membership = membershipRepository.findByMember(member);
      if (membership != null) {
        membershipEndDate = membership.getEndDate();
      }
    }
    return mapToUserDTO(user, membershipEndDate);
  }

  private UserDTO mapToUserDTO(User user, LocalDate membershipEndDate) {
    LocalDate dateOfBirth = user instanceof Member member ? member.getDateOfBirth() : null;
    return new UserDTO(user.getUserId(), user.getRole(), user.getName(), user.getEmail(), user.getPhone(),
        user.isActive(), dateOfBirth, membershipEndDate);
  }

  private MembershipDTO mapToMembershipDTO(Membership membership) {
    LocalDate today = LocalDate.now();
    LocalDate monday = today.with(DayOfWeek.MONDAY);
    int used = (int) bookingRepository.countBookingsInWeek(membership.getMember(), monday, monday.plusDays(6));
    return new MembershipDTO(membership.getMember().getUserId(), membership.getStartDate(),
        membership.getEndDate(), !membership.getEndDate().isBefore(today), used,
        Math.max(0, GymRules.WEEKLY_LIMIT - used));
  }
}
