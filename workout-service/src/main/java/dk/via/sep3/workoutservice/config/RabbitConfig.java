package dk.via.sep3.workoutservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// the same exchange and queue as in the Booking Service, so it does not matter which service starts first
@Configuration
public class RabbitConfig {

  @Bean
  public TopicExchange gymEvents() {
    return new TopicExchange("gym.events");
  }

  @Bean
  public Queue notificationQueue() {
    return new Queue("notification.queue");
  }

  @Bean
  public Binding notificationBinding(TopicExchange gymEvents, Queue notificationQueue) {
    return BindingBuilder.bind(notificationQueue).to(gymEvents).with("#");
  }

  @Bean
  public MessageConverter jsonMessageConverter() {
    return new JacksonJsonMessageConverter();
  }
}
