package dk.via.sep3.bookingservice.repository;

import dk.via.sep3.bookingservice.model.FitnessClass;
import dk.via.sep3.bookingservice.model.Member;
import dk.via.sep3.bookingservice.model.WaitingListEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// waiting lists (table waiting_list_entry)
public interface WaitingListEntryRepository extends JpaRepository<WaitingListEntry, Integer> {

  // the place of one member on the waiting list of one class (null if there is none)
  WaitingListEntry findByFitnessClassAndMember(FitnessClass fitnessClass, Member member);

  // the waiting list of one class, first in line first
  List<WaitingListEntry> findByFitnessClassOrderByJoinedAtAscEntryIdAsc(FitnessClass fitnessClass);

  // all waiting lists one member is on
  List<WaitingListEntry> findByMember(Member member);

  // SELECT count(*) FROM waiting_list_entry WHERE class_id = ?
  long countByFitnessClass(FitnessClass fitnessClass);
}
