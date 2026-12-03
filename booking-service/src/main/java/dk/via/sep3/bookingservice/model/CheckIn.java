package dk.via.sep3.bookingservice.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Entity class for CheckIn: the member came to the class they booked (used for the attendance rate)
@Entity
public class CheckIn {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer checkInId;
  @OneToOne
  @JoinColumn(name = "booking_id", nullable = false, unique = true)  // at most one check-in per booking (1:1)
  private Booking booking;
  @Column(nullable = false)
  private LocalDateTime checkedInAt;

  // NoArg Constructor
  public CheckIn() {
  }

  // AllArgs Constructor
  public CheckIn(Integer checkInId, Booking booking, LocalDateTime checkedInAt) {
    this.checkInId = checkInId;
    this.booking = booking;
    this.checkedInAt = checkedInAt;
  }

  public Integer getCheckInId() { return checkInId; }
  public void setCheckInId(Integer checkInId) { this.checkInId = checkInId; }

  public Booking getBooking() { return booking; }
  public void setBooking(Booking booking) { this.booking = booking; }

  public LocalDateTime getCheckedInAt() { return checkedInAt; }
  public void setCheckedInAt(LocalDateTime checkedInAt) { this.checkedInAt = checkedInAt; }

  @Override
  public String toString() {
    return "CheckIn{" +
        "checkInId=" + checkInId +
        ", bookingId=" + (booking == null ? null : booking.getBookingId()) +
        ", checkedInAt=" + checkedInAt +
        '}';
  }
}
