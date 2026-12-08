package dk.via.sep3.workoutservice.repository;

import dk.via.sep3.workoutservice.model.WorkoutPlanRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface WorkoutPlanRequestRepository extends JpaRepository<WorkoutPlanRequest, Integer> {
  List<WorkoutPlanRequest> findByTrainerIdOrderByRequestedAtDesc(Integer trainerId);

  boolean existsByMemberIdAndStatus(Integer memberId, String status);

  long countByTrainerIdAndStatus(Integer trainerId, String status);

  // when the member's last plan was finished (null if never), for the 4-week rule
  @Query("select max(r.finishedAt) from WorkoutPlanRequest r where r.memberId = :memberId")
  LocalDateTime findLastFinishedAt(@Param("memberId") Integer memberId);

  // when the trainer last got a request (null if never), for the tie rule
  @Query("select max(r.requestedAt) from WorkoutPlanRequest r where r.trainerId = :trainerId")
  LocalDateTime findLastRequestedAt(@Param("trainerId") Integer trainerId);
}
