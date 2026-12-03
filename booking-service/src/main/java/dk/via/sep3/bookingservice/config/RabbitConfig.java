package dk.via.sep3.bookingservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

  // the Booking and Workout services publish their events here (routing keys like "booking.confirmed")
  @Bean
  public TopicExchange gymEvents() {
    return new TopicExchange("gym.events");
  }

  // the durable queue the Notification Service reads; declared here too, so no event is lost
  // when the Notification Service is down or has not been started yet
  @Bean
  public Queue notificationQueue() {
    return new Queue("notification.queue");
  }

  // "#" = every routing key: the Notification Service gets all events
  @Bean
  public Binding notificationBinding(TopicExchange gymEvents, Queue notificationQueue) {
    return BindingBuilder.bind(notificationQueue).to(gymEvents).with("#");
  }

  // send the events as JSON, so the C# Notification Service can read them
  @Bean
  public MessageConverter jsonMessageConverter() {
    return new JacksonJsonMessageConverter();
  }
}
