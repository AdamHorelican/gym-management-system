package dk.via.sep3.bookingservice.service;

// the numbers from the gym rules in the README
public final class GymRules {
  public static final int WEEKLY_LIMIT = 2;                // classes per member per week (Monday to Sunday)
  public static final int BOOKING_DAYS_AHEAD = 14;         // members can book up to 14 days ahead
  public static final int WAITING_LIST_CLOSES_HOURS = 2;   // the waiting list closes 2 hours before the class
  public static final int CHECK_IN_OPENS_MINUTES = 15;     // check-in opens 15 minutes before the class starts
  public static final int MIN_CAPACITY = 1;
  public static final int MAX_CAPACITY = 15;

  private GymRules() {
  }
}
