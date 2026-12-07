package dk.via.sep3.workoutservice.service;

import dk.via.sep3.workoutservice.dto.NotificationEvent;
import dk.via.sep3.workoutservice.dto.UserInfoDTO;
import dk.via.sep3.workoutservice.model.WorkoutPlan;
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

@Component
public class NotificationPublisher {
  private static final Logger log = LoggerFactory.getLogger(NotificationPublisher.class);

  private final RabbitTemplate rabbitTemplate;
  private final TopicExchange gymEvents;

  @Autowired
  public NotificationPublisher(RabbitTemplate rabbitTemplate, TopicExchange gymEvents) {
    this.rabbitTemplate = rabbitTemplate;
    this.gymEvents = gymEvents;
  }

  public void planReady(UserInfoDTO member, String trainerName, WorkoutPlan plan) {
    NotificationEvent event = new NotificationEvent("PLAN_READY", member.id(), member.name(), member.email(),
        "Your workout plan is ready",
        trainerName + " has finished your plan: " + plan.getTitle() + ".",
        LocalDateTime.now().withNano(0));
    publish("plan.ready", event);
  }

  // sends the event after the database transaction has committed
  private void publish(String routingKey, NotificationEvent event) {
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      send(routingKey, event);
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
      rabbitTemplate.convertAndSend(gymEvents.getName(), routingKey, event);
      log.info("Sent {} for member {}", event.type(), event.memberId());
    } catch (AmqpException e) {
      // RabbitMQ is not running: the plan is saved anyway, only this notification is lost
      log.warn("Could not send {} to RabbitMQ: {}", event.type(), e.getMessage());
    }
  }
}
