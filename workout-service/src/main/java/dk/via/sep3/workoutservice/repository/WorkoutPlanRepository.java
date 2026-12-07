package dk.via.sep3.workoutservice.repository;

import dk.via.sep3.workoutservice.model.WorkoutPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkoutPlanRepository extends JpaRepository<WorkoutPlan, Integer> {
  WorkoutPlan findByMemberId(Integer memberId);

  List<WorkoutPlan> findByTrainerIdOrderByUpdatedAtDesc(Integer trainerId);

  List<WorkoutPlan> findAllByOrderByUpdatedAtDesc();
}
