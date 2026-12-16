package dk.via.sep3.apigateway;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

// Integration tests: they call the running system through the API gateway, like the website does, so every test goes
// through REST, the gateway's token check, gRPC, the services, the databases on the Pi and RabbitMQ.
// All services must be running. A normal "mvnw test" skips this class (tag "integration"); run it from IntelliJ, or:
//   ./mvnw test -Dgroups=integration -DexcludedGroups=none
// The admin login is read from booking-service/.env (ADMIN_EMAIL, ADMIN_PASSWORD).
// Each run makes its own trainer, members, class type and classes next week, named IT-<time>, and at the end
// cancels the classes and deactivates the users (the gateway has no delete).
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class GymIntegrationTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String PASSWORD = "Test-1234";

  private final HttpClient http = HttpClient.newBuilder()
      .version(HttpClient.Version.HTTP_1_1)
      .connectTimeout(Duration.ofSeconds(10))
      .build();
  private final String apiUrl = setting("GATEWAY_URL", "http://localhost:8080") + "/api/v1";
  private final String prefix = "IT-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMdd-HHmmss"));
  private final List<Integer> classIds = new ArrayList<>();
  private final List<Integer> userIds = new ArrayList<>();
  private final Map<LocalDate, List<LocalTime[]>> busyTimes = new HashMap<>();

  private String admin;
  private String trainer;
  private int trainerId;
  private int classTypeId;

  @BeforeAll
  void createTestTrainerAndClassType() {
    admin = login(setting("ADMIN_EMAIL", "admin@example.com"), setting("ADMIN_PASSWORD", null));
    Response classType = send("POST", "/class-types", admin,
        Map.of("name", prefix + " Yoga", "description", "Made by GymIntegrationTest"));
    assertThat(classType.status()).as("create class type: %s", classType.body()).isEqualTo(201);
    classTypeId = number(classType.json(), "id");
    trainerId = newUser("TRAINER", "trainer");
    trainer = login(emailOf("trainer"), PASSWORD);
  }

  @AfterAll
  void cancelClassesAndDeactivateUsers() {
    if (admin == null) {
      return;                                  // the admin could not log in, so nothing was made
    }
    for (int classId : classIds) {
      send("PUT", "/classes/" + classId + "/cancel", admin, null);         // already cancelled ones answer 409
    }
    for (int userId : userIds) {
      send("PUT", "/users/" + userId + "/active?active=false", admin, null);
    }
    send("PUT", "/class-types/" + classTypeId, admin,
        Map.of("name", prefix + " Yoga", "description", "Made by GymIntegrationTest", "active", false));
  }

  // 1. Login and roles (UC1, NFR 5 and 6)
  @Test
  @Order(1)
  void loginGivesATokenAndTheGatewayChecksTheRole() {
    newUser("MEMBER", "roles");
    Response memberLogin = send("POST", "/auth/login", null, Map.of("email", emailOf("roles"), "password", PASSWORD));
    String member = (String) memberLogin.json().get("token");

    assertThat(memberLogin.status()).isEqualTo(200);
    assertThat(memberLogin.json().get("role")).isEqualTo("MEMBER");
    assertThat(send("POST", "/auth/login", null, Map.of("email", emailOf("roles"), "password", "wrong")).status())
        .isEqualTo(401);
    assertThat(send("GET", "/users/all", admin, null).status()).isEqualTo(200);
    assertThat(send("GET", "/users/all", member, null).status()).isEqualTo(403);     // members can not see users
    assertThat(send("GET", "/users/all", null, null).status()).isEqualTo(401);       // no token
  }

  // 2. Schedule a class (UC4)
  @Test
  @Order(2)
  void trainerSchedulesAClassAndAnOverlappingClassIsRefused() {
    LocalTime[] slot = new LocalTime[2];
    LocalDate day = freeSlot(slot);
    Response created = send("POST", "/classes", trainer, classBody(day, slot[0], slot[1], 10));
    assertThat(created.status()).as("schedule: %s", created.body()).isEqualTo(201);
    classIds.add(number(created.json(), "id"));
    assertThat(number(created.json(), "trainerId")).isEqualTo(trainerId);

    Response overlapping = send("POST", "/classes", trainer,
        classBody(day, slot[0].plusMinutes(15), slot[1].plusMinutes(15), 10));

    assertThat(overlapping.status()).isEqualTo(409);
    assertThat(overlapping.message()).startsWith("The room is already used by");
  }

  // 3. Book and the weekly limit (UC5)
  @Test
  @Order(3)
  void memberBooksTwoClassesInAWeekAndTheThirdIsRefused() {
    String member = newMemberToken("weekly");
    int first = newClass(10);
    int second = newClass(10);
    int third = newClass(10);                  // all three are next week

    assertThat(book(member, first).status()).isEqualTo(201);
    assertThat(book(member, second).status()).isEqualTo(201);
    Response refused = book(member, third);

    assertThat(refused.status()).isEqualTo(409);
    assertThat(refused.message()).isEqualTo("You have already booked 2 classes in that week (Monday to Sunday).");
  }

  // 4. The waiting list moves the next member in (UC5)
  @Test
  @Order(4)
  void cancellingMovesTheWaitingMemberIntoTheClass() {
    String first = newMemberToken("first");
    int secondId = newUser("MEMBER", "second");
    String second = login(emailOf("second"), PASSWORD);
    int fullClass = newClass(1);
    assertThat(book(first, fullClass).status()).isEqualTo(201);
    Response full = book(second, fullClass);
    assertThat(full.status()).isEqualTo(409);
    assertThat(full.message()).isEqualTo("The class is full. You can join the waiting list.");
    assertThat(send("POST", "/waiting-list", second, Map.of("classId", fullClass)).status()).isEqualTo(201);

    assertThat(send("DELETE", "/bookings/class/" + fullClass, first, null).status()).isEqualTo(204);

    Map<String, Object> participants = send("GET", "/classes/" + fullClass + "/participants", admin, null).json();
    assertThat(memberIds(participants.get("bookings"))).containsExactly(secondId);
    assertThat(memberIds(participants.get("waitingList"))).isEmpty();
  }

  // 5. Cancel a class (UC4)
  @Test
  @Order(5)
  void bookedMemberSeesACancelledClassAsCancelled() {
    String member = newMemberToken("cancel");
    int yogaClass = newClass(10);
    assertThat(book(member, yogaClass).status()).isEqualTo(201);

    assertThat(send("PUT", "/classes/" + yogaClass + "/cancel", trainer, null).status()).isEqualTo(200);

    Map<String, Object> seen = send("GET", "/classes/" + yogaClass, member, null).json();
    assertThat(seen.get("status")).isEqualTo("CANCELLED");
    assertThat(seen.get("myStatus")).isEqualTo("CANCELLED");
    assertThat(send("GET", "/bookings/me", member, null).list()).isEmpty();
  }

  // 6. Workout plan from request to member (UC7 and UC8)
  @Test
  @Order(6)
  void workoutPlanGoesFromTheRequestToTheMember() {
    String member = newMemberToken("plan");
    Response request = send("POST", "/plan-requests", member, Map.of("goal", "Build strength",
        "experienceLevel", "Beginner", "daysPerWeek", 3, "limitations", "", "notes", "Made by GymIntegrationTest"));
    assertThat(request.status()).as("plan request: %s", request.body()).isEqualTo(201);
    // the new trainer has no requests yet, so the fair choice gives the request to them
    assertThat(number(request.json(), "trainerId"))
        .as("the request went to another trainer: an active trainer without any requests exists").isEqualTo(trainerId);

    Map<String, Object> plan = Map.of("title", prefix + " plan", "goal", "Build strength", "notes", "",
        "exercises", List.of(Map.of("name", "Squat", "sets", 3, "repetitions", 8, "weight", 40, "restPeriod", 90,
            "notes", "")));
    Response finished = send("POST", "/plan-requests/" + number(request.json(), "id") + "/plan", trainer, plan);
    assertThat(finished.status()).as("finish plan: %s", finished.body()).isEqualTo(201);

    Map<String, Object> myPlan = send("GET", "/workout-plans/me", member, null).json();
    assertThat(object(myPlan.get("plan")).get("title")).isEqualTo(prefix + " plan");
    assertThat(myPlan.get("hasWaitingRequest")).isEqualTo(false);
  }

  // 7. Notifications through RabbitMQ (UC10): Booking Service -> RabbitMQ -> Notification Service -> gateway
  @Test
  @Order(7)
  void bookingConfirmationArrivesThroughRabbitMQ() throws InterruptedException {
    String member = newMemberToken("notified");
    assertThat(book(member, newClass(10)).status()).isEqualTo(201);

    boolean arrived = false;
    for (int second = 0; second < 20 && !arrived; second++) {
      Map<String, Object> answer = send("GET", "/notifications/me", member, null).json();
      for (Object notification : (List<?>) answer.get("notifications")) {
        arrived = arrived || "BOOKING_CONFIRMED".equals(object(notification).get("type"));
      }
      if (!arrived) {
        Thread.sleep(1000);
      }
    }
    assertThat(arrived).as("a BOOKING_CONFIRMED notification within 20 seconds").isTrue();
  }

  // 8. Concurrency (NFR 3): five members press "Book" on the last place at the same moment
  @Test
  @Order(8)
  void fiveMembersBookTheLastPlaceAtTheSameMoment() {
    int lastPlace = newClass(1);
    List<HttpRequest> requests = new ArrayList<>();
    for (int i = 1; i <= 5; i++) {
      requests.add(HttpRequest.newBuilder(URI.create(apiUrl + "/bookings"))
          .timeout(Duration.ofSeconds(60))
          .header("Authorization", "Bearer " + newMemberToken("race-" + i))
          .header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of("classId", lastPlace))))
          .build());
    }

    // all five requests are sent before any answer comes back
    List<CompletableFuture<HttpResponse<String>>> answers = new ArrayList<>();
    for (HttpRequest request : requests) {
      answers.add(http.sendAsync(request, HttpResponse.BodyHandlers.ofString()));
    }
    List<Integer> statuses = new ArrayList<>();
    for (CompletableFuture<HttpResponse<String>> answer : answers) {
      statuses.add(answer.join().statusCode());
    }

    assertThat(Collections.frequency(statuses, 201)).as("bookings that worked: %s", statuses).isEqualTo(1);
    assertThat(Collections.frequency(statuses, 409)).as("bookings refused as full: %s", statuses).isEqualTo(4);
    Map<String, Object> participants = send("GET", "/classes/" + lastPlace + "/participants", admin, null).json();
    assertThat(memberIds(participants.get("bookings"))).hasSize(1);
  }

  // ---------- helpers ----------

  record Response(int status, String body) {
    Map<String, Object> json() {
      return object(JSON.readValue(body, Map.class));
    }

    List<?> list() {
      return JSON.readValue(body, List.class);
    }

    String message() {
      return (String) json().get("message");
    }
  }

  private Response send(String method, String path, String token, Object body) {
    HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(apiUrl + path)).timeout(Duration.ofSeconds(30));
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    if (body == null) {
      request.method(method, HttpRequest.BodyPublishers.noBody());
    } else {
      request.header("Content-Type", "application/json");
      request.method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
    }
    try {
      HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
      return new Response(response.statusCode(), response.body());
    } catch (IOException e) {
      throw new UncheckedIOException("The gateway does not answer on " + apiUrl + ". Are all services running?", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }

  private String login(String email, String password) {
    Response response = send("POST", "/auth/login", null, Map.of("email", email, "password", password));
    assertThat(response.status()).as("login as %s: %s", email, response.body()).isEqualTo(200);
    return (String) response.json().get("token");
  }

  // a new user named IT-<time> <label>; members get a membership for 1 month
  private int newUser(String role, String label) {
    Map<String, Object> user = new HashMap<>();
    user.put("role", role);
    user.put("name", prefix + " " + label);
    user.put("email", emailOf(label));
    user.put("phone", "");
    user.put("password", PASSWORD);
    if (role.equals("MEMBER")) {
      user.put("dateOfBirth", "2000-01-01");
      user.put("membershipEndDate", LocalDate.now().plusMonths(1).toString());
    }
    Response response = send("POST", "/users", admin, user);
    assertThat(response.status()).as("create %s: %s", label, response.body()).isEqualTo(201);
    int id = number(response.json(), "id");
    userIds.add(id);
    return id;
  }

  private String newMemberToken(String label) {
    newUser("MEMBER", label);
    return login(emailOf(label), PASSWORD);
  }

  private String emailOf(String label) {
    return (prefix + "-" + label).toLowerCase() + "@example.com";
  }

  // a class of 30 minutes next week with the test trainer, in a time the room is free
  private int newClass(int capacity) {
    LocalTime[] slot = new LocalTime[2];
    LocalDate day = freeSlot(slot);
    Response response = send("POST", "/classes", admin, classBody(day, slot[0], slot[1], capacity));
    assertThat(response.status()).as("schedule: %s", response.body()).isEqualTo(201);
    int id = number(response.json(), "id");
    classIds.add(id);
    return id;
  }

  // finds a free half hour next week between 19:00 and 23:00 (the room is shared with the demo classes)
  private LocalDate freeSlot(LocalTime[] slot) {
    LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    for (int i = 0; i < 7; i++) {
      LocalDate day = monday.plusDays(i);
      List<LocalTime[]> busy = busyTimes.computeIfAbsent(day, this::scheduledTimes);
      for (LocalTime start = LocalTime.of(19, 0); start.isBefore(LocalTime.of(23, 0)); start = start.plusMinutes(30)) {
        LocalTime end = start.plusMinutes(30);
        boolean free = true;
        for (LocalTime[] other : busy) {
          free = free && !(start.isBefore(other[1]) && other[0].isBefore(end));
        }
        if (free) {
          busy.add(new LocalTime[] {start, end.plusMinutes(30)});   // keeps the next half hour free as well
          slot[0] = start;
          slot[1] = end;
          return day;
        }
      }
    }
    throw new IllegalStateException("No free half hour between 19:00 and 23:00 next week");
  }

  private List<LocalTime[]> scheduledTimes(LocalDate day) {
    List<LocalTime[]> times = new ArrayList<>();
    for (Object c : send("GET", "/classes?from=" + day + "&to=" + day, admin, null).list()) {
      Map<String, Object> fitnessClass = object(c);
      if (!"CANCELLED".equals(fitnessClass.get("status"))) {         // the gateway says OPEN or FULL
        times.add(new LocalTime[] {LocalTime.parse((String) fitnessClass.get("startTime")),
            LocalTime.parse((String) fitnessClass.get("endTime"))});
      }
    }
    return times;
  }

  private Map<String, Object> classBody(LocalDate day, LocalTime start, LocalTime end, int capacity) {
    return Map.of("classTypeId", classTypeId, "trainerId", trainerId, "date", day.toString(),
        "startTime", start.toString(), "endTime", end.toString(), "capacity", capacity);
  }

  private Response book(String member, int classId) {
    return send("POST", "/bookings", member, Map.of("classId", classId));
  }

  private static List<Integer> memberIds(Object list) {
    List<Integer> ids = new ArrayList<>();
    for (Object entry : (List<?>) list) {
      ids.add(number(object(entry), "memberId"));
    }
    return ids;
  }

  private static int number(Map<String, Object> json, String field) {
    return ((Number) json.get(field)).intValue();
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> object(Object json) {
    return (Map<String, Object>) json;
  }

  // a setting from -D, from an environment variable or from booking-service/.env
  private static String setting(String key, String fallback) {
    String value = System.getProperty(key, System.getenv(key));
    for (Path file : List.of(Path.of("../booking-service/.env"), Path.of("booking-service/.env"))) {
      if (value == null && Files.exists(file)) {
        value = readEnvFile(file, key);
      }
    }
    if (value == null) {
      value = fallback;
    }
    if (value == null) {
      throw new IllegalStateException(key + " is missing: add it to booking-service/.env or run with -D" + key + "=...");
    }
    return value;
  }

  private static String readEnvFile(Path file, String key) {
    try {
      for (String line : Files.readAllLines(file)) {
        String text = line.trim();
        if (text.startsWith(key + "=")) {
          return text.substring(key.length() + 1).trim().replaceAll("^\"|\"$", "");
        }
      }
    } catch (IOException e) {
      return null;
    }
    return null;
  }
}
