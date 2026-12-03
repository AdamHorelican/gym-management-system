package dk.via.sep3.bookingservice.repository;

import dk.via.sep3.bookingservice.model.FitnessClass;
import dk.via.sep3.bookingservice.model.Trainer;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

// classes (table fitness_class)
public interface FitnessClassRepository extends JpaRepository<FitnessClass, Integer> {

  // SELECT ... FOR UPDATE: locks the class row, so two bookings of the same class wait for each other
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from FitnessClass c where c.classId = :id")
  FitnessClass findByIdForUpdate(@Param("id") Integer id);

  // classes between two dates (both included), in time order
  List<FitnessClass> findByDateBetweenOrderByDateAscStartTimeAsc(LocalDate from, LocalDate to);

  // classes of one trainer, in time order
  List<FitnessClass> findByTrainerOrderByDateAscStartTimeAsc(Trainer trainer);

  // classes on one day with one status, for the rule "classes can not overlap"
  List<FitnessClass> findByDateAndStatus(LocalDate date, String status);
}
