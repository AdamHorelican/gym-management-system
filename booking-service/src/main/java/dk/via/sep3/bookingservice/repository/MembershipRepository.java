package dk.via.sep3.bookingservice.repository;

import dk.via.sep3.bookingservice.model.Member;
import dk.via.sep3.bookingservice.model.Membership;
import org.springframework.data.jpa.repository.JpaRepository;

// memberships (table membership)
public interface MembershipRepository extends JpaRepository<Membership, Integer> {

  // SELECT * FROM membership WHERE member_id = ?  (null if the member has none)
  Membership findByMember(Member member);
}
