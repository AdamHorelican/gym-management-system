package dk.via.sep3.bookingservice.model;

import jakarta.persistence.*;

import java.time.LocalDate;

// Entity class for Membership: one per member, the member can book classes until the end date
@Entity
public class Membership {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer membershipId;
  @OneToOne
  @JoinColumn(name = "member_id", nullable = false, unique = true)   // one membership per member (1:1)
  private Member member;
  @Column(nullable = false)
  private LocalDate startDate;
  @Column(nullable = false)
  private LocalDate endDate;

  // NoArg Constructor
  public Membership() {
  }

  // AllArgs Constructor
  public Membership(Integer membershipId, Member member, LocalDate startDate, LocalDate endDate) {
    this.membershipId = membershipId;
    this.member = member;
    this.startDate = startDate;
    this.endDate = endDate;
  }

  public Integer getMembershipId() { return membershipId; }
  public void setMembershipId(Integer membershipId) { this.membershipId = membershipId; }

  public Member getMember() { return member; }
  public void setMember(Member member) { this.member = member; }

  public LocalDate getStartDate() { return startDate; }
  public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

  public LocalDate getEndDate() { return endDate; }
  public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

  @Override
  public String toString() {
    return "Membership{" +
        "membershipId=" + membershipId +
        ", memberId=" + (member == null ? null : member.getUserId()) +
        ", startDate=" + startDate +
        ", endDate=" + endDate +
        '}';
  }
}
