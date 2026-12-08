package dk.via.sep3.workoutservice.service;

import dk.via.sep3.workoutservice.dto.ExerciseDTO;
import dk.via.sep3.workoutservice.dto.MyPlanDTO;
import dk.via.sep3.workoutservice.dto.NewPlanRequestDTO;
import dk.via.sep3.workoutservice.dto.PlanRequestDTO;
import dk.via.sep3.workoutservice.dto.SavePlanDTO;
import dk.via.sep3.workoutservice.dto.UserInfoDTO;
import dk.via.sep3.workoutservice.dto.WorkoutPlanDTO;
import dk.via.sep3.workoutservice.exception.InvalidInputException;
import dk.via.sep3.workoutservice.exception.NotAllowedException;
import dk.via.sep3.workoutservice.exception.NotFoundException;
import dk.via.sep3.workoutservice.exception.RuleViolationException;
import dk.via.sep3.workoutservice.model.Exercise;
import dk.via.sep3.workoutservice.model.WorkoutPlan;
import dk.via.sep3.workoutservice.model.WorkoutPlanRequest;
import dk.via.sep3.workoutservice.repository.WorkoutPlanRepository;
import dk.via.sep3.workoutservice.repository.WorkoutPlanRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class WorkoutPlanServiceImpl implements WorkoutPlanService {
  private static final Logger log = LoggerFactory.getLogger(WorkoutPlanServiceImpl.class);
  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
  private static final String MEMBER = "MEMBER";
  private static final String TRAINER = "TRAINER";
  private static final String ADMIN = "ADMIN";

  private final WorkoutPlanRequestRepository requestRepository;
  private final WorkoutPlanRepository planRepository;
  private final BookingClient bookingClient;
  private final NotificationPublisher notificationPublisher;

  @Autowired
  public WorkoutPlanServiceImpl(WorkoutPlanRequestRepository requestRepository, WorkoutPlanRepository planRepository,
      BookingClient bookingClient, NotificationPublisher notificationPublisher) {
    this.requestRepository = requestRepository;
    this.planRepository = planRepository;
    this.bookingClient = bookingClient;
    this.notificationPublisher = notificationPublisher;
  }

  @Override
  @Transactional
  public PlanRequestDTO sendPlanRequest(NewPlanRequestDTO dto) {
    if (dto.memberId() == null) {
      throw new InvalidInputException("memberId is required.");
    }
    if (isBlank(dto.goal()) || isBlank(dto.experienceLevel()) || dto.daysPerWeek() == null
        || dto.daysPerWeek() < WorkoutRules.MIN_DAYS_PER_WEEK || dto.daysPerWeek() > WorkoutRules.MAX_DAYS_PER_WEEK) {
      throw new InvalidInputException("Choose your goal, experience level and training days.");
    }
    UserInfoDTO member = bookingClient.getMember(dto.memberId());

    if (requestRepository.existsByMemberIdAndStatus(member.id(), WorkoutPlanRequest.NEW)) {
      throw new RuleViolationException("You already have a request waiting for a trainer.");
    }
    LocalDate canRequestFrom = canRequestFrom(member.id());
    if (canRequestFrom != null) {
      throw new RuleViolationException("You can request a new plan from " + canRequestFrom.format(DAY) + ".");
    }
    Integer trainerId = chooseTrainer();

    WorkoutPlanRequest request = new WorkoutPlanRequest(null, member.id(), trainerId, dto.goal().trim(),
        dto.experienceLevel().trim(), dto.daysPerWeek(), trimOrNull(dto.limitations()), trimOrNull(dto.notes()),
        WorkoutPlanRequest.NEW, now(), null);
    request = requestRepository.save(request);
    log.info("Added {}", request);
    return mapToPlanRequestDTO(request, member.name());
  }

  @Override
  @Transactional(readOnly = true)
  public MyPlanDTO getMyPlan(int memberId) {
    UserInfoDTO member = bookingClient.getMember(memberId);
    WorkoutPlan plan = planRepository.findByMemberId(member.id());
    WorkoutPlanDTO planDTO = null;
    if (plan != null) {
      planDTO = mapToWorkoutPlanDTO(plan, member.name(), bookingClient.getUser(plan.getTrainerId()).name());
    }
    boolean waiting = requestRepository.existsByMemberIdAndStatus(member.id(), WorkoutPlanRequest.NEW);
    return new MyPlanDTO(planDTO, waiting, canRequestFrom(member.id()));
  }

  @Override
  @Transactional(readOnly = true)
  public List<PlanRequestDTO> getAssignedRequests(int callerId, String callerRole) {
    if (!TRAINER.equals(callerRole)) {
      throw new NotAllowedException("Only trainers have plan requests.");
    }
    Map<Integer, String> memberNames = bookingClient.getNames(MEMBER);
    List<PlanRequestDTO> requests = new ArrayList<>();
    for (WorkoutPlanRequest request : requestRepository.findByTrainerIdOrderByRequestedAtDesc(callerId)) {
      requests.add(mapToPlanRequestDTO(request, memberNames.get(request.getMemberId())));
    }
    requests.sort(Comparator.comparing((PlanRequestDTO r) -> !WorkoutPlanRequest.NEW.equals(r.status())));
    return requests;
  }

  @Override
  @Transactional(readOnly = true)
  public PlanRequestDTO getPlanRequest(int requestId, int callerId, String callerRole) {
    WorkoutPlanRequest request = findRequest(requestId);
    boolean ownRequest = TRAINER.equals(callerRole) && request.getTrainerId().equals(callerId);
    if (!ownRequest && !ADMIN.equals(callerRole)) {
      throw new NotAllowedException("A trainer can only see the requests given to them.");
    }
    return mapToPlanRequestDTO(request, bookingClient.getMember(request.getMemberId()).name());
  }

  @Override
  @Transactional
  public WorkoutPlanDTO finishPlan(int requestId, SavePlanDTO dto) {
    WorkoutPlanRequest request = findRequest(requestId);
    if (!TRAINER.equals(dto.callerRole()) || !request.getTrainerId().equals(dto.callerId())) {
      throw new NotAllowedException("Only the trainer the request is given to can make the plan.");
    }
    if (!WorkoutPlanRequest.NEW.equals(request.getStatus())) {
      throw new RuleViolationException("This request already has a plan.");
    }
    List<Exercise> exercises = checkPlan(dto);
    // ask the Booking Service first: if it can not be reached, nothing is saved
    UserInfoDTO member = bookingClient.getMember(request.getMemberId());
    String trainerName = bookingClient.getUser(dto.callerId()).name();

    WorkoutPlan plan = planRepository.findByMemberId(request.getMemberId());
    if (plan == null) {
      plan = new WorkoutPlan(null, request.getMemberId(), dto.callerId(), null, null, null, null);
    }
    plan.setTrainerId(dto.callerId());
    plan.setTitle(dto.title().trim());
    plan.setGoal(goalOf(dto, request.getGoal()));
    plan.setNotes(trimOrNull(dto.notes()));
    plan.setUpdatedAt(now());
    plan.replaceExercises(exercises);
    plan = planRepository.saveAndFlush(plan);           // flush, so the new exercises get their ids

    request.setStatus(WorkoutPlanRequest.PLAN_READY);
    request.setFinishedAt(now());                      // the 4 weeks are counted from here
    requestRepository.save(request);

    notificationPublisher.planReady(member, trainerName, plan);
    log.info("Finished {} for {}", plan, request);
    return mapToWorkoutPlanDTO(plan, member.name(), trainerName);
  }

  @Override
  @Transactional(readOnly = true)
  public List<WorkoutPlanDTO> getAllPlans(int callerId, String callerRole, Integer trainerId, String search) {
    List<WorkoutPlan> plans;
    if (TRAINER.equals(callerRole)) {
      plans = planRepository.findByTrainerIdOrderByUpdatedAtDesc(callerId);
    } else if (ADMIN.equals(callerRole)) {
      plans = trainerId == null || trainerId <= 0
          ? planRepository.findAllByOrderByUpdatedAtDesc()
          : planRepository.findByTrainerIdOrderByUpdatedAtDesc(trainerId);
    } else {
      throw new NotAllowedException("Only trainers and admins can see the workout plans.");
    }

    Map<Integer, String> memberNames = bookingClient.getNames(MEMBER);
    Map<Integer, String> trainerNames = bookingClient.getNames(TRAINER);
    List<WorkoutPlanDTO> result = new ArrayList<>();
    for (WorkoutPlan plan : plans) {
      String memberName = memberNames.getOrDefault(plan.getMemberId(), "");
      if (!isBlank(search) && !memberName.toLowerCase().contains(search.trim().toLowerCase())) {
        continue;
      }
      result.add(mapToWorkoutPlanDTO(plan, memberName, trainerNames.get(plan.getTrainerId())));
    }
    return result;
  }

  @Override
  @Transactional(readOnly = true)
  public WorkoutPlanDTO getPlan(int planId, int callerId, String callerRole) {
    WorkoutPlan plan = findPlanToChange(planId, callerId, callerRole);
    return mapToWorkoutPlanDTO(plan, bookingClient.getMember(plan.getMemberId()).name(),
        bookingClient.getUser(plan.getTrainerId()).name());
  }

  @Override
  @Transactional
  public WorkoutPlanDTO updatePlan(int planId, SavePlanDTO dto) {
    WorkoutPlan plan = findPlanToChange(planId, dto.callerId(), dto.callerRole());
    List<Exercise> exercises = checkPlan(dto);
    plan.setTitle(dto.title().trim());
    plan.setGoal(goalOf(dto, plan.getGoal()));
    plan.setNotes(trimOrNull(dto.notes()));
    plan.setUpdatedAt(now());
    plan.replaceExercises(exercises);
    planRepository.saveAndFlush(plan);
    log.info("Updated {}", plan);
    return mapToWorkoutPlanDTO(plan, bookingClient.getMember(plan.getMemberId()).name(),
        bookingClient.getUser(plan.getTrainerId()).name());
  }

  // the active trainer with the fewest unfinished requests; on a tie the one who got a request longest ago
  private Integer chooseTrainer() {
    List<UserInfoDTO> trainers = bookingClient.getActiveTrainers();
    if (trainers.isEmpty()) {
      throw new RuleViolationException("No trainer is available right now. Please try again later.");
    }
    Integer bestId = null;
    long bestCount = Long.MAX_VALUE;
    LocalDateTime bestLast = null;
    for (UserInfoDTO trainer : trainers) {
      long count = requestRepository.countByTrainerIdAndStatus(trainer.id(), WorkoutPlanRequest.NEW);
      LocalDateTime last = requestRepository.findLastRequestedAt(trainer.id());   // null = never got one
      boolean better = count < bestCount
          || (count == bestCount && gotRequestEarlier(last, bestLast));
      if (better) {
        bestId = trainer.id();
        bestCount = count;
        bestLast = last;
      }
    }
    return bestId;
  }

  private boolean gotRequestEarlier(LocalDateTime a, LocalDateTime b) {
    if (a == null) {
      return b != null;
    }
    return b != null && a.isBefore(b);
  }

  private LocalDate canRequestFrom(Integer memberId) {
    LocalDateTime lastFinished = requestRepository.findLastFinishedAt(memberId);
    if (lastFinished == null) {
      return null;
    }
    LocalDate from = lastFinished.toLocalDate().plusWeeks(WorkoutRules.WEEKS_BETWEEN_REQUESTS);
    return from.isAfter(LocalDate.now()) ? from : null;
  }

  private List<Exercise> checkPlan(SavePlanDTO dto) {
    if (isBlank(dto.title())) {
      throw new InvalidInputException("Enter a plan title.");
    }
    if (dto.exercises() == null || dto.exercises().isEmpty()) {
      throw new InvalidInputException("Add at least one exercise.");
    }
    List<Exercise> exercises = new ArrayList<>();
    for (ExerciseDTO e : dto.exercises()) {
      if (isBlank(e.name())) {
        throw new InvalidInputException("Give every exercise a name.");
      }
      if (e.sets() == null || e.sets() <= 0 || e.repetitions() == null || e.repetitions() <= 0) {
        throw new InvalidInputException("Sets and repetitions must be whole numbers.");
      }
      exercises.add(new Exercise(null, null, e.name().trim(), e.sets(), e.repetitions(), e.weight(),
          e.restPeriod(), trimOrNull(e.notes())));
    }
    return exercises;
  }

  private WorkoutPlan findPlanToChange(int planId, Integer callerId, String callerRole) {
    WorkoutPlan plan = planRepository.findById(planId).orElse(null);
    if (plan == null) {
      throw new NotFoundException("Workout plan " + planId + " does not exist.");
    }
    boolean ownPlan = TRAINER.equals(callerRole) && plan.getTrainerId().equals(callerId);
    if (!ownPlan && !ADMIN.equals(callerRole)) {
      throw new NotAllowedException("A trainer can only change the plans of their own members.");
    }
    return plan;
  }

  private WorkoutPlanRequest findRequest(int requestId) {
    WorkoutPlanRequest request = requestRepository.findById(requestId).orElse(null);
    if (request == null) {
      throw new NotFoundException("Plan request " + requestId + " does not exist.");
    }
    return request;
  }

  private String goalOf(SavePlanDTO dto, String fallback) {
    return isBlank(dto.goal()) ? fallback : dto.goal().trim();
  }

  private boolean isBlank(String text) {
    return text == null || text.isBlank();
  }

  private String trimOrNull(String text) {
    return isBlank(text) ? null : text.trim();
  }

  private LocalDateTime now() {
    return LocalDateTime.now().withNano(0);
  }

  private PlanRequestDTO mapToPlanRequestDTO(WorkoutPlanRequest request, String memberName) {
    return new PlanRequestDTO(request.getRequestId(), request.getMemberId(), memberName, request.getTrainerId(),
        request.getGoal(), request.getExperienceLevel(), request.getDaysPerWeek(), request.getLimitations(),
        request.getNotes(), request.getStatus(), request.getRequestedAt(), request.getFinishedAt());
  }

  private WorkoutPlanDTO mapToWorkoutPlanDTO(WorkoutPlan plan, String memberName, String trainerName) {
    List<ExerciseDTO> exercises = new ArrayList<>();
    for (Exercise e : plan.getExercises()) {
      exercises.add(new ExerciseDTO(e.getExerciseId(), e.getName(), e.getSets(), e.getRepetitions(), e.getWeight(),
          e.getRestPeriod(), e.getNotes()));
    }
    return new WorkoutPlanDTO(plan.getPlanId(), plan.getMemberId(), memberName, plan.getTrainerId(), trainerName,
        plan.getTitle(), plan.getGoal(), plan.getNotes(), plan.getUpdatedAt(), exercises);
  }
}
