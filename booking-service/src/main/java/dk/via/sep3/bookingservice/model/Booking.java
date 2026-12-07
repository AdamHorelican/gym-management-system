package dk.via.sep3.bookingservice.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"class_id", "member_id"}))   // no double bookings
public class Booking {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer bookingId;
  @ManyToOne
  @JoinColumn(name = "class_id", nullable = false)
  private FitnessClass fitnessClass;
  @ManyToOne
  @JoinColumn(name = "member_id", nullable = false)
  private Member member;
  @Column(nullable = false)
  private LocalDateTime bookedAt;

  public Booking() {
  }

  public Booking(Integer bookingId, FitnessClass fitnessClass, Member member, LocalDateTime bookedAt) {
    this.bookingId = bookingId;
    this.fitnessClass = fitnessClass;
    this.member = member;
    this.bookedAt = bookedAt;
  }

  public Integer getBookingId() { return bookingId; }
  public void setBookingId(Integer bookingId) { this.bookingId = bookingId; }

  public FitnessClass getFitnessClass() { return fitnessClass; }
  public void setFitnessClass(FitnessClass fitnessClass) { this.fitnessClass = fitnessClass; }

  public Member getMember() { return member; }
  public void setMember(Member member) { this.member = member; }

  public LocalDateTime getBookedAt() { return bookedAt; }
  public void setBookedAt(LocalDateTime bookedAt) { this.bookedAt = bookedAt; }

  @Override
  public String toString() {
    return "Booking{" +
        "bookingId=" + bookingId +
        ", classId=" + (fitnessClass == null ? null : fitnessClass.getClassId()) +
        ", memberId=" + (member == null ? null : member.getUserId()) +
        ", bookedAt=" + bookedAt +
        '}';
  }
}
