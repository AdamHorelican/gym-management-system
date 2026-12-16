package dk.via.sep3.workoutservice.service;

import dk.via.sep3.workoutservice.dto.ExerciseDTO;
import dk.via.sep3.workoutservice.dto.MyPlanDTO;
import dk.via.sep3.workoutservice.dto.NewPlanRequestDTO;
import dk.via.sep3.workoutservice.dto.NotificationEvent;
import dk.via.sep3.workoutservice.dto.PlanRequestDTO;
import dk.via.sep3.workoutservice.dto.SavePlanDTO;
import dk.via.sep3.workoutservice.dto.UserInfoDTO;
import dk.via.sep3.workoutservice.dto.WorkoutPlanDTO;
import dk.via.sep3.workoutservice.exception.InvalidInputException;
import dk.via.sep3.workoutservice.exception.NotAllowedException;
import dk.via.sep3.workoutservice.exception.RuleViolationException;
import dk.via.sep3.workoutservice.model.WorkoutPlanRequest;
import dk.via.sep3.workoutservice.repository.WorkoutPlanRepository;
import dk.via.sep3.workoutservice.repository.WorkoutPlanRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// White-box tests of WorkoutPlanServiceImpl: plan requests, the fair choice of trainer, the 4-week rule and plans.
// The Booking Service is not running in the tests: a Mockito mock of BookingClient answers with these users.
// The tests are ordered with ZOMB+E: Zero, One, Many, Boundary, Exception.
@SpringBootTest
@ActiveProfiles("test")                        // H2 instead of PostgreSQL, no .env needed
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WorkoutPlanServiceImplTest {

  private static final UserInfoDTO ANNA = new UserInfoDTO(1, "Anna Jensen", "anna.jensen@example.com", "MEMBER", true);
  private static final UserInfoDTO LUCAS = new UserInfoDTO(2, "Lucas Nielsen", "lucas.nielsen@example.com", "MEMBER", true);
  private static final UserInfoDTO EMMA = new UserInfoDTO(3, "Emma Pedersen", "emma.pedersen@example.com", "MEMBER", true);
  private static final UserInfoDTO MIKKEL = new UserInfoDTO(10, "Mikkel Hansen", "mikkel.hansen@example.com", "TRAINER", true);
  private static final UserInfoDTO SOFIE = new UserInfoDTO(11, "Sofie Larsen", "sofie.larsen@example.com", "TRAINER", true);
  private static final int ADMIN_ID = 99;

  @Autowired WorkoutPlanService workoutPlanService;
  @Autowired WorkoutPlanRequestRepository requestRepository;
  @Autowired WorkoutPlanRepository planRepository;
  @MockitoBean BookingClient bookingClient;    // instead of gRPC calls to the Booking Service
  @MockitoBean RabbitTemplate rabbitTemplate;  // no RabbitMQ in the tests: they check what would be sent

  @BeforeEach
  void setUp() {
    planRepository.deleteAll();                // the exercises are deleted with their plan
    requestRepository.deleteAll();

    for (UserInfoDTO user : List.of(ANNA, LUCAS, EMMA, MIKKEL, SOFIE)) {
      when(bookingClient.getUser(user.id())).thenReturn(user);
    }
    for (UserInfoDTO member : List.of(ANNA, LUCAS, EMMA)) {
      when(bookingClient.getMember(member.id())).thenReturn(member);
    }
    when(bookingClient.getActiveTrainers()).thenReturn(List.of(MIKKEL, SOFIE));
    when(bookingClient.getNames("MEMBER")).thenReturn(Map.of(1, "Anna Jensen", 2, "Lucas Nielsen", 3, "Emma Pedersen"));
    when(bookingClient.getNames("TRAINER")).thenReturn(Map.of(10, "Mikkel Hansen", 11, "Sofie Larsen"));
  }

  // ---------- Zero ----------

  @Test
  @Order(1)
  void noActiveTrainerMeansTheRequestIsRefused() {
    when(bookingClient.getActiveTrainers()).thenReturn(List.of());

    assertThatThrownBy(() -> workoutPlanService.sendPlanRequest(form(ANNA, 3)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("No trainer is available right now. Please try again later.");
  }

  @Test
  @Order(2)
  void memberWithoutPlanOrRequestCanRequestNow() {
    MyPlanDTO myPlan = workoutPlanService.getMyPlan(ANNA.id());

    assertThat(myPlan.plan()).isNull();
    assertThat(myPlan.hasWaitingRequest()).isFalse();
    assertThat(myPlan.canRequestFrom()).isNull();
  }

  // ---------- One ----------

  @Test
  @Order(10)
  void requestIsSavedAsNewForATrainer() {
    PlanRequestDTO request = workoutPlanService.sendPlanRequest(form(ANNA, 3));

    assertThat(request.status()).isEqualTo("NEW");
    assertThat(request.memberName()).isEqualTo("Anna Jensen");
    assertThat(request.trainerId()).isEqualTo(MIKKEL.id());     // nobody has requests: the first trainer
    assertThat(workoutPlanService.getMyPlan(ANNA.id()).hasWaitingRequest()).isTrue();
  }

  @Test
  @Order(11)
  void finishingTheRequestSavesThePlanAndTellsTheMember() {
    PlanRequestDTO request = workoutPlanService.sendPlanRequest(form(ANNA, 3));

    WorkoutPlanDTO plan = workoutPlanService.finishPlan(request.id(),
        plan(MIKKEL.id(), "TRAINER", "Strength basics", exercise("Squat", 3, 8), exercise("Plank", 3, 1)));

    assertThat(plan.title()).isEqualTo("Strength basics");
    assertThat(plan.trainerName()).isEqualTo("Mikkel Hansen");
    assertThat(plan.exercises()).hasSize(2);
    assertThat(requestRepository.findById(request.id()).orElseThrow().getStatus())
        .isEqualTo(WorkoutPlanRequest.PLAN_READY);
    assertThat(workoutPlanService.getMyPlan(ANNA.id()).plan().id()).isEqualTo(plan.id());
    // the member is told through RabbitMQ
    ArgumentCaptor<NotificationEvent> event = ArgumentCaptor.forClass(NotificationEvent.class);
    verify(rabbitTemplate).convertAndSend(eq("gym.events"), eq("plan.ready"), event.capture());
    assertThat(event.getValue().type()).isEqualTo("PLAN_READY");
    assertThat(event.getValue().memberEmail()).isEqualTo("anna.jensen@example.com");
  }

  // ---------- Many ----------

  @Test
  @Order(20)
  void requestGoesToTheTrainerWithTheFewestUnfinishedRequests() {
    PlanRequestDTO first = workoutPlanService.sendPlanRequest(form(ANNA, 3));
    PlanRequestDTO second = workoutPlanService.sendPlanRequest(form(LUCAS, 3));

    assertThat(first.trainerId()).isEqualTo(MIKKEL.id());
    assertThat(second.trainerId()).isEqualTo(SOFIE.id());       // Mikkel has 1 unfinished request, Sofie 0
  }

  @Test
  @Order(21)
  void onATieTheTrainerWhoGotARequestLongestAgoGetsIt() {
    workoutPlanService.sendPlanRequest(form(ANNA, 3));                         // Mikkel
    PlanRequestDTO lucas = workoutPlanService.sendPlanRequest(form(LUCAS, 3)); // Sofie
    // Sofie got her request 2 hours ago, Mikkel just now
    WorkoutPlanRequest sofiesRequest = requestRepository.findById(lucas.id()).orElseThrow();
    sofiesRequest.setRequestedAt(LocalDateTime.now().minusHours(2));
    requestRepository.save(sofiesRequest);

    // both have 1 unfinished request, so the one who waited longest gets the next one
    assertThat(workoutPlanService.sendPlanRequest(form(EMMA, 3)).trainerId()).isEqualTo(SOFIE.id());
  }

  @Test
  @Order(22)
  void trainerSeesOnlyTheirOwnRequestsWithWaitingOnesFirst() {
    PlanRequestDTO anna = workoutPlanService.sendPlanRequest(form(ANNA, 3));   // Mikkel
    workoutPlanService.sendPlanRequest(form(LUCAS, 3));                        // Sofie
    workoutPlanService.finishPlan(anna.id(), plan(MIKKEL.id(), "TRAINER", "Strength", exercise("Squat", 3, 8)));
    PlanRequestDTO emma = workoutPlanService.sendPlanRequest(form(EMMA, 3));   // Mikkel again (0 unfinished)

    List<PlanRequestDTO> mikkels = workoutPlanService.getAssignedRequests(MIKKEL.id(), "TRAINER");

    assertThat(emma.trainerId()).isEqualTo(MIKKEL.id());
    assertThat(mikkels).extracting(PlanRequestDTO::memberName).containsExactly("Emma Pedersen", "Anna Jensen");
    assertThat(mikkels).extracting(PlanRequestDTO::status).containsExactly("NEW", "PLAN_READY");
  }

  @Test
  @Order(23)
  void trainerListsTheirOwnPlansAndTheAdminListsAll() {
    PlanRequestDTO anna = workoutPlanService.sendPlanRequest(form(ANNA, 3));   // Mikkel
    PlanRequestDTO lucas = workoutPlanService.sendPlanRequest(form(LUCAS, 3)); // Sofie
    workoutPlanService.finishPlan(anna.id(), plan(MIKKEL.id(), "TRAINER", "Strength", exercise("Squat", 3, 8)));
    workoutPlanService.finishPlan(lucas.id(), plan(SOFIE.id(), "TRAINER", "Cardio", exercise("Bike", 1, 1)));

    assertThat(workoutPlanService.getAllPlans(MIKKEL.id(), "TRAINER", null, null))
        .extracting(WorkoutPlanDTO::memberName).containsExactly("Anna Jensen");
    assertThat(workoutPlanService.getAllPlans(ADMIN_ID, "ADMIN", null, null)).hasSize(2);
    assertThat(workoutPlanService.getAllPlans(ADMIN_ID, "ADMIN", null, " lucas "))
        .extracting(WorkoutPlanDTO::memberName).containsExactly("Lucas Nielsen");
  }

  // ---------- Boundary ----------

  @Test
  @Order(30)
  void daysPerWeekMustBeFrom1To7() {
    assertThatThrownBy(() -> workoutPlanService.sendPlanRequest(form(ANNA, 0)))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("Choose your goal, experience level and training days.");
    assertThatThrownBy(() -> workoutPlanService.sendPlanRequest(form(ANNA, 8)))
        .isInstanceOf(InvalidInputException.class)
        .hasMessage("Choose your goal, experience level and training days.");
    assertThat(workoutPlanService.sendPlanRequest(form(ANNA, 1)).daysPerWeek()).isEqualTo(1);
    assertThat(workoutPlanService.sendPlanRequest(form(LUCAS, 7)).daysPerWeek()).isEqualTo(7);
  }

  @Test
  @Order(31)
  void newRequestIsPossibleExactly4WeeksAfterTheLastPlan() {
    PlanRequestDTO first = workoutPlanService.sendPlanRequest(form(ANNA, 3));
    workoutPlanService.finishPlan(first.id(), plan(MIKKEL.id(), "TRAINER", "Strength", exercise("Squat", 3, 8)));
    WorkoutPlanRequest finished = requestRepository.findById(first.id()).orElseThrow();

    // 1 day short of 4 weeks: refused, with the first possible date
    finished.setFinishedAt(LocalDateTime.now().minusWeeks(4).plusDays(1));
    requestRepository.save(finished);
    String tomorrow = LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH));
    assertThatThrownBy(() -> workoutPlanService.sendPlanRequest(form(ANNA, 3)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("You can request a new plan from " + tomorrow + ".");

    // exactly 4 weeks: allowed
    finished.setFinishedAt(LocalDateTime.now().minusWeeks(4));
    requestRepository.save(finished);
    assertThat(workoutPlanService.sendPlanRequest(form(ANNA, 3)).status()).isEqualTo("NEW");
  }

  @Test
  @Order(32)
  void newPlanReplacesTheOldPlanOfTheMember() {
    PlanRequestDTO first = workoutPlanService.sendPlanRequest(form(ANNA, 3));
    WorkoutPlanDTO oldPlan = workoutPlanService.finishPlan(first.id(),
        plan(MIKKEL.id(), "TRAINER", "Strength", exercise("Squat", 3, 8)));
    WorkoutPlanRequest finished = requestRepository.findById(first.id()).orElseThrow();
    finished.setFinishedAt(LocalDateTime.now().minusWeeks(4));
    requestRepository.save(finished);
    PlanRequestDTO second = workoutPlanService.sendPlanRequest(form(ANNA, 3));

    // the old plan stays visible while the new request waits
    assertThat(workoutPlanService.getMyPlan(ANNA.id()).plan().title()).isEqualTo("Strength");
    WorkoutPlanDTO newPlan = workoutPlanService.finishPlan(second.id(),
        plan(second.trainerId(), "TRAINER", "Strength 2", exercise("Deadlift", 4, 5)));

    assertThat(newPlan.id()).isEqualTo(oldPlan.id());           // still one plan per member
    assertThat(newPlan.exercises()).extracting(ExerciseDTO::name).containsExactly("Deadlift");
    assertThat(planRepository.count()).isEqualTo(1);
  }

  // ---------- Exception ----------

  @Test
  @Order(40)
  void missingGoalLevelOrDaysIsRefused() {
    String message = "Choose your goal, experience level and training days.";
    assertThatThrownBy(() -> workoutPlanService.sendPlanRequest(new NewPlanRequestDTO(ANNA.id(), " ", "Beginner", 3, null, null)))
        .isInstanceOf(InvalidInputException.class).hasMessage(message);
    assertThatThrownBy(() -> workoutPlanService.sendPlanRequest(new NewPlanRequestDTO(ANNA.id(), "Build strength", null, 3, null, null)))
        .isInstanceOf(InvalidInputException.class).hasMessage(message);
    assertThatThrownBy(() -> workoutPlanService.sendPlanRequest(new NewPlanRequestDTO(ANNA.id(), "Build strength", "Beginner", null, null, null)))
        .isInstanceOf(InvalidInputException.class).hasMessage(message);
  }

  @Test
  @Order(41)
  void onlyOneWaitingRequestPerMember() {
    workoutPlanService.sendPlanRequest(form(ANNA, 3));

    assertThatThrownBy(() -> workoutPlanService.sendPlanRequest(form(ANNA, 4)))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("You already have a request waiting for a trainer.");
  }

  @Test
  @Order(42)
  void planWithoutTitleOrExercisesOrWithZeroSetsIsRefused() {
    PlanRequestDTO request = workoutPlanService.sendPlanRequest(form(ANNA, 3));
    int mikkel = MIKKEL.id();

    assertThatThrownBy(() -> workoutPlanService.finishPlan(request.id(), plan(mikkel, "TRAINER", " ", exercise("Squat", 3, 8))))
        .isInstanceOf(InvalidInputException.class).hasMessage("Enter a plan title.");
    assertThatThrownBy(() -> workoutPlanService.finishPlan(request.id(), plan(mikkel, "TRAINER", "Strength")))
        .isInstanceOf(InvalidInputException.class).hasMessage("Add at least one exercise.");
    assertThatThrownBy(() -> workoutPlanService.finishPlan(request.id(), plan(mikkel, "TRAINER", "Strength", exercise("Squat", 0, 8))))
        .isInstanceOf(InvalidInputException.class).hasMessage("Sets and repetitions must be whole numbers.");
    assertThatThrownBy(() -> workoutPlanService.finishPlan(request.id(), plan(mikkel, "TRAINER", "Strength", exercise("Squat", 3, 0))))
        .isInstanceOf(InvalidInputException.class).hasMessage("Sets and repetitions must be whole numbers.");
    assertThatThrownBy(() -> workoutPlanService.finishPlan(request.id(), plan(mikkel, "TRAINER", "Strength", exercise(" ", 3, 8))))
        .isInstanceOf(InvalidInputException.class).hasMessage("Give every exercise a name.");
  }

  @Test
  @Order(43)
  void onlyTheAssignedTrainerCanFinishTheRequest() {
    PlanRequestDTO request = workoutPlanService.sendPlanRequest(form(ANNA, 3));    // Mikkel

    assertThatThrownBy(() -> workoutPlanService.finishPlan(request.id(), plan(SOFIE.id(), "TRAINER", "Strength", exercise("Squat", 3, 8))))
        .isInstanceOf(NotAllowedException.class)
        .hasMessage("Only the trainer the request is given to can make the plan.");
    assertThatThrownBy(() -> workoutPlanService.finishPlan(request.id(), plan(ADMIN_ID, "ADMIN", "Strength", exercise("Squat", 3, 8))))
        .isInstanceOf(NotAllowedException.class)
        .hasMessage("Only the trainer the request is given to can make the plan.");
  }

  @Test
  @Order(44)
  void requestCanOnlyBeFinishedOnce() {
    PlanRequestDTO request = workoutPlanService.sendPlanRequest(form(ANNA, 3));
    workoutPlanService.finishPlan(request.id(), plan(MIKKEL.id(), "TRAINER", "Strength", exercise("Squat", 3, 8)));

    assertThatThrownBy(() -> workoutPlanService.finishPlan(request.id(), plan(MIKKEL.id(), "TRAINER", "Again", exercise("Squat", 3, 8))))
        .isInstanceOf(RuleViolationException.class)
        .hasMessage("This request already has a plan.");
  }

  @Test
  @Order(45)
  void trainerCanOnlySeeAndEditTheirOwnRequestsAndPlans() {
    PlanRequestDTO request = workoutPlanService.sendPlanRequest(form(ANNA, 3));    // Mikkel
    WorkoutPlanDTO plan = workoutPlanService.finishPlan(request.id(),
        plan(MIKKEL.id(), "TRAINER", "Strength", exercise("Squat", 3, 8)));

    assertThatThrownBy(() -> workoutPlanService.getPlanRequest(request.id(), SOFIE.id(), "TRAINER"))
        .isInstanceOf(NotAllowedException.class)
        .hasMessage("A trainer can only see the requests given to them.");
    assertThatThrownBy(() -> workoutPlanService.updatePlan(plan.id(), plan(SOFIE.id(), "TRAINER", "Mine now", exercise("Run", 1, 1))))
        .isInstanceOf(NotAllowedException.class)
        .hasMessage("A trainer can only change the plans of their own members.");
    // the admin may edit every plan
    assertThat(workoutPlanService.updatePlan(plan.id(), plan(ADMIN_ID, "ADMIN", "Edited by admin", exercise("Run", 1, 1)))
        .title()).isEqualTo("Edited by admin");
  }

  @Test
  @Order(46)
  void membersCanNotSeeRequestsOrTheListOfPlans() {
    assertThatThrownBy(() -> workoutPlanService.getAssignedRequests(ANNA.id(), "MEMBER"))
        .isInstanceOf(NotAllowedException.class)
        .hasMessage("Only trainers have plan requests.");
    assertThatThrownBy(() -> workoutPlanService.getAllPlans(ANNA.id(), "MEMBER", null, null))
        .isInstanceOf(NotAllowedException.class)
        .hasMessage("Only trainers and admins can see the workout plans.");
  }

  // the request form a member sends
  private NewPlanRequestDTO form(UserInfoDTO member, Integer daysPerWeek) {
    return new NewPlanRequestDTO(member.id(), "Build strength", "Beginner", daysPerWeek, "", "Trained at home");
  }

  // what a trainer or admin sends to finish or edit a plan
  private SavePlanDTO plan(int callerId, String callerRole, String title, ExerciseDTO... exercises) {
    return new SavePlanDTO(callerId, callerRole, title, "", "Warm up first", List.of(exercises));
  }

  private ExerciseDTO exercise(String name, Integer sets, Integer repetitions) {
    return new ExerciseDTO(null, name, sets, repetitions, 40.0, 90, "");
  }
}
