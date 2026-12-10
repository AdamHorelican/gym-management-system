package dk.via.sep3.bookingservice.repository;

import dk.via.sep3.bookingservice.model.Member;
import dk.via.sep3.bookingservice.model.Membership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MembershipRepository extends JpaRepository<Membership, Integer> {

  // SELECT * FROM membership WHERE member_id = ?  (null if the member has none)
  Membership findByMember(Member member);

  // all memberships with their member in one query, so a list of users does not need one query per member
  @Query("SELECT ms FROM Membership ms JOIN FETCH ms.member")
  List<Membership> findAllWithMember();
}
