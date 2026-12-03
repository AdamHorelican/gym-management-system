package dk.via.sep3.bookingservice.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Entity class for WaitingListEntry: a member waits for a place in a full class (junction table)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"class_id", "member_id"}))   // once per list
public class WaitingListEntry {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer entryId;
  @ManyToOne
  @JoinColumn(name = "class_id", nullable = false)
  private FitnessClass fitnessClass;
  @ManyToOne
  @JoinColumn(name = "member_id", nullable = false)
  private Member member;
  @Column(nullable = false)
  private LocalDateTime joinedAt;                        // the position on the list is the order of joinedAt

  // NoArg Constructor
  public WaitingListEntry() {
  }

  // AllArgs Constructor
  public WaitingListEntry(Integer entryId, FitnessClass fitnessClass, Member member, LocalDateTime joinedAt) {
    this.entryId = entryId;
    this.fitnessClass = fitnessClass;
    this.member = member;
    this.joinedAt = joinedAt;
  }

  public Integer getEntryId() { return entryId; }
  public void setEntryId(Integer entryId) { this.entryId = entryId; }

  public FitnessClass getFitnessClass() { return fitnessClass; }
  public void setFitnessClass(FitnessClass fitnessClass) { this.fitnessClass = fitnessClass; }

  public Member getMember() { return member; }
  public void setMember(Member member) { this.member = member; }

  public LocalDateTime getJoinedAt() { return joinedAt; }
  public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }

  @Override
  public String toString() {
    return "WaitingListEntry{" +
        "entryId=" + entryId +
        ", classId=" + (fitnessClass == null ? null : fitnessClass.getClassId()) +
        ", memberId=" + (member == null ? null : member.getUserId()) +
        ", joinedAt=" + joinedAt +
        '}';
  }
}
