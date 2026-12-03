package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.NotificationEvent;
import dk.via.sep3.bookingservice.model.Booking;
import dk.via.sep3.bookingservice.model.FitnessClass;
import dk.via.sep3.bookingservice.model.Member;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// publishes events to RabbitMQ; the Notification Service saves them in the app and sends the emails
@Component
public class NotificationPublisher {
  private static final Logger log = LoggerFactory.getLogger(NotificationPublisher.class);
  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH);

  private final RabbitTemplate rabbitTemplate;
  private final TopicExchange gymEvents;

  @Autowired
  public NotificationPublisher(RabbitTemplate rabbitTemplate, TopicExchange gymEvents) {
    this.rabbitTemplate = rabbitTemplate;
    this.gymEvents = gymEvents;
  }

  // the member booked a class
  public void bookingConfirmed(Booking booking) {
    FitnessClass fitnessClass = booking.getFitnessClass();
    String className = fitnessClass.getClassType().getName();
    publish("booking.confirmed", event("BOOKING_CONFIRMED", booking.getMember(),
        "Booking confirmed: " + className,
        "You are booked for " + className + " on " + when(fitnessClass) + "."));
  }

  // the member was moved from the waiting list into the class
  public void movedFromWaitingList(Booking booking) {
    FitnessClass fitnessClass = booking.getFitnessClass();
    String className = fitnessClass.getClassType().getName();
    publish("booking.moved-from-waiting-list", event("MOVED_FROM_WAITING_LIST", booking.getMember(),
        "You got a place in " + className,
        "A place became free in " + className + " on " + when(fitnessClass)
            + ". You have been moved from the waiting list into the class."));
  }

  // a class the member booked was cancelled
  public void classCancelled(Member member, FitnessClass fitnessClass) {
    String className = fitnessClass.getClassType().getName();
    publish("class.cancelled", event("CLASS_CANCELLED", member,
        "Class cancelled: " + className,
        className + " on " + when(fitnessClass) + " has been cancelled."));
  }

  // for example "Monday 7 December 2026 at 17:00"
  private String when(FitnessClass fitnessClass) {
    return fitnessClass.getDate().format(DAY) + " at " + fitnessClass.getStartTime();
  }

  private NotificationEvent event(String type, Member member, String title, String message) {
    return new NotificationEvent(type, member.getUserId(), member.getName(), member.getEmail(), title, message,
        LocalDateTime.now().withNano(0));
  }

  // sends the event after the database transaction has committed, so a change that is rolled back sends nothing
  private void publish(String routingKey, NotificationEvent event) {
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      send(routingKey, event);   // no transaction: send right away
      return;
    }
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
      @Override
      public void afterCommit() {
        send(routingKey, event);
      }
    });
  }

  private void send(String routingKey, NotificationEvent event) {
    try {
      rabbitTemplate.convertAndSend(gymEvents.getName(), routingKey, event);   // exchange, routing key, payload
      log.info("Sent {} for member {}", event.type(), event.memberId());
    } catch (AmqpException e) {
      // RabbitMQ is not running: the booking is saved anyway, only this notification is lost
      log.warn("Could not send {} to RabbitMQ: {}", event.type(), e.getMessage());
    }
  }
}
