package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.CreateUserDTO;
import dk.via.sep3.bookingservice.dto.MembershipDTO;
import dk.via.sep3.bookingservice.dto.UserDTO;
import dk.via.sep3.bookingservice.exception.InvalidInputException;
import dk.via.sep3.bookingservice.exception.LoginFailedException;
import dk.via.sep3.bookingservice.exception.RuleViolationException;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// White-box tests of UserServiceImpl: accounts, login with hashed passwords and memberships.
// The tests are ordered with ZOMB+E: Zero, One, Many, Boundary, Exception.
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserServiceImplTest extends ServiceTestBase {

  // ---------- Zero ----------

  @Test
  @Order(1)
  void newMemberHasUsedNoClassesThisWeek() {
    int lars = newMember("Lars Hansen");

    MembershipDTO membership = userService.getMembership(lars);

    assertThat(membership.active()).isTrue();
    assertThat(membership.classesUsedThisWeek()).isZero();
    assertThat(membership.classesLeftThisWeek()).isEqualTo(2);
  }

  // ---------- One ----------

  @Test
  @Order(10)
  void adminCreatesAMemberWithAMembership() {
    UserDTO lars = userService.addUser(new CreateUserDTO("MEMBER", " Lars Hansen ", "Lars.Hansen@Example.com",
        "20112233", "secret", LocalDate.of(2000, 1, 1), LocalDate.now().plusMonths(1)));

    assertThat(lars.role()).isEqualTo("MEMBER");
    assertThat(lars.name()).isEqualTo("Lars Hansen");
    assertThat(lars.email()).isEqualTo("lars.hansen@example.com");
    assertThat(lars.active()).isTrue();
    assertThat(userService.getMembership(lars.id()).endDate()).isEqualTo(LocalDate.now().plusMonths(1));
  }

  @Test
  @Order(11)
  void loginWorksWithTheRightPasswordAndOnlyTheHashIsStored() {
    int lars = newMember("Lars Hansen");

    assertThat(userService.login("Lars.Hansen@example.com", "secret").id()).isEqualTo(lars);
    // NFR 7: the password itself is never stored
    assertThat(userRepository.findById(lars).orElseThrow().getPasswordHash()).doesNotContain("secret");
  }

  @Test
  @Order(12)
  void bookingCountsAsAClassUsedThisWeek() {
    skipNearMidnight();
    int lars = newMember("Lars Hansen");
    bookingService.bookClass(lars, newClass(inMinutes(30), 10));        // a class later today

    MembershipDTO membership = userService.getMembership(lars);

    assertThat(membership.classesUsedThisWeek()).isEqualTo(1);
    assertThat(membership.classesLeftThisWeek()).isEqualTo(1);
  }

  // ---------- Many ----------

  @Test
  @Order(20)
  void userListCanBeFilteredByRole() {
    newMember("Lars Hansen");
    newMember("Emma Larsen");
    newTrainer("Mikkel Holm");                                          // Anna is the other trainer

    assertThat(userService.getAllUsers("MEMBER")).extracting(UserDTO::name)
        .containsExactly("Emma Larsen", "Lars Hansen");
    assertThat(userService.getAllUsers("TRAINER")).extracting(UserDTO::name)
        .containsExactly("Anna Jensen", "Mikkel Holm");
    assertThat(userService.getAllUsers(null)).hasSize(4);
    assertThat(userService.getAllUsers("MEMBER")).allMatch(member -> member.membershipEndDate() != null);
  }

  // ---------- Boundary ----------

  @Test
  @Order(30)
  void extendAddsOneMonthToTheEndDateOfAnActiveMembership() {
    int lars = newMember("Lars Hansen");                                // ends in 1 month

    assertThat(userService.extendMembership(lars).endDate()).isEqualTo(LocalDate.now().plusMonths(1).plusMonths(1));
  }

  @Test
  @Order(31)
  void extendAnEndedMembershipGivesOneMonthFromToday() {
    int lars = newMember("Lars Hansen");
    setMembershipEnd(lars, LocalDate.now().minusDays(10));

    MembershipDTO extended = userService.extendMembership(lars);

    assertThat(extended.endDate()).isEqualTo(LocalDate.now().plusMonths(1));
    assertThat(extended.active()).isTrue();
  }

  @Test
  @Order(32)
  void membershipEndingTodayIsStillActive() {
    int lars = newMember("Lars Hansen");
    setMembershipEnd(lars, LocalDate.now());

    assertThat(userService.getMembership(lars).active()).isTrue();
  }

  // ---------- Exception ----------

  @Test
  @Order(40)
  void emailThatIsAlreadyUsedIsRefused() {
    newMember("Lars Hansen");

    assertThatThrownBy(() -> userService.addUser(new CreateUserDTO("TRAINER", "Lars Hansen",
        "LARS.HANSEN@example.com", "", "secret", null, null)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("Another account already uses LARS.HANSEN@example.com.");
  }

  @Test
  @Order(41)
  void emptyNameOrEmailIsRefused() {
    assertThatThrownBy(() -> userService.addUser(new CreateUserDTO("MEMBER", " ", "lars@example.com", "", "secret",
        null, LocalDate.now().plusMonths(1))))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("Name and email are required.");
  }

  @Test
  @Order(42)
  void invalidEmailIsRefused() {
    // the use case says "bad" and "not-an-email" are refused
    assertThatThrownBy(() -> userService.addUser(new CreateUserDTO("MEMBER", "Lars Hansen", "not-an-email", "",
        "secret", null, LocalDate.now().plusMonths(1))))
        .isInstanceOf(InvalidInputException.class);
  }

  @Test
  @Order(43)
  void emptyPasswordIsRefused() {
    assertThatThrownBy(() -> userService.addUser(new CreateUserDTO("MEMBER", "Lars Hansen", "lars@example.com", "",
        "", null, LocalDate.now().plusMonths(1))))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("Give the new user a temporary password.");
  }

  @Test
  @Order(44)
  void memberWithoutMembershipEndDateIsRefused() {
    assertThatThrownBy(() -> userService.addUser(new CreateUserDTO("MEMBER", "Lars Hansen", "lars@example.com", "",
        "secret", null, null)))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("A member needs a membership end date.");
  }

  @Test
  @Order(45)
  void membershipEndDateInThePastIsRefused() {
    assertThatThrownBy(() -> userService.addUser(new CreateUserDTO("MEMBER", "Lars Hansen", "lars@example.com", "",
        "secret", null, LocalDate.now().minusDays(1))))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("The membership end date can not be in the past.");
  }

  @Test
  @Order(46)
  void loginWithAWrongPasswordFails() {
    newMember("Lars Hansen");

    assertThatThrownBy(() -> userService.login("lars.hansen@example.com", "wrong"))
        .isInstanceOf(LoginFailedException.class)
        .hasMessage("Wrong email or password.");
    assertThatThrownBy(() -> userService.login("nobody@example.com", "secret"))
        .isInstanceOf(LoginFailedException.class)
        .hasMessage("Wrong email or password.");
  }

  @Test
  @Order(47)
  void deactivatedAccountCanNotLogIn() {
    int lars = newMember("Lars Hansen");
    userService.setUserActive(lars, false);

    assertThatThrownBy(() -> userService.login("lars.hansen@example.com", "secret"))
        .isInstanceOf(LoginFailedException.class)
        .hasMessage("This account is deactivated.");
  }
}
