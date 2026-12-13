package dk.via.sep3.apigateway.config;

import dk.via.sep3.generated.BookingServiceGrpc;
import dk.via.sep3.generated.ClassTypeServiceGrpc;
import dk.via.sep3.generated.FitnessClassServiceGrpc;
import dk.via.sep3.generated.NotificationServiceGrpc;
import dk.via.sep3.generated.StatisticsServiceGrpc;
import dk.via.sep3.generated.UserServiceGrpc;
import dk.via.sep3.generated.WorkoutServiceGrpc;
import io.grpc.ManagedChannel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.client.GrpcChannelFactory;

@Configuration
public class GrpcClientConfig {
  // how long the gateway waits for a service; writes go to the database on the Pi and can take a few seconds
  public static final int DEADLINE_SECONDS = 10;

  @Value("${booking.service.grpc.address}")
  private String bookingServiceAddress;
  @Value("${workout.service.grpc.address}")
  private String workoutServiceAddress;
  @Value("${notification.service.grpc.address}")
  private String notificationServiceAddress;

  // one channel per service, shared by all the stubs of that service
  @Bean
  public ManagedChannel bookingChannel(GrpcChannelFactory channels) {
    return channels.createChannel(bookingServiceAddress);
  }

  @Bean
  public ManagedChannel workoutChannel(GrpcChannelFactory channels) {
    return channels.createChannel(workoutServiceAddress);
  }

  @Bean
  public ManagedChannel notificationChannel(GrpcChannelFactory channels) {
    return channels.createChannel(notificationServiceAddress);
  }

  @Bean
  public UserServiceGrpc.UserServiceBlockingStub userServiceStub(ManagedChannel bookingChannel) {
    return UserServiceGrpc.newBlockingStub(bookingChannel);
  }

  @Bean
  public ClassTypeServiceGrpc.ClassTypeServiceBlockingStub classTypeServiceStub(ManagedChannel bookingChannel) {
    return ClassTypeServiceGrpc.newBlockingStub(bookingChannel);
  }

  @Bean
  public FitnessClassServiceGrpc.FitnessClassServiceBlockingStub fitnessClassServiceStub(
      ManagedChannel bookingChannel) {
    return FitnessClassServiceGrpc.newBlockingStub(bookingChannel);
  }

  @Bean
  public BookingServiceGrpc.BookingServiceBlockingStub bookingServiceStub(ManagedChannel bookingChannel) {
    return BookingServiceGrpc.newBlockingStub(bookingChannel);
  }

  @Bean
  public StatisticsServiceGrpc.StatisticsServiceBlockingStub statisticsServiceStub(ManagedChannel bookingChannel) {
    return StatisticsServiceGrpc.newBlockingStub(bookingChannel);
  }

  @Bean
  public WorkoutServiceGrpc.WorkoutServiceBlockingStub workoutServiceStub(ManagedChannel workoutChannel) {
    return WorkoutServiceGrpc.newBlockingStub(workoutChannel);
  }

  @Bean
  public NotificationServiceGrpc.NotificationServiceBlockingStub notificationServiceStub(
      ManagedChannel notificationChannel) {
    return NotificationServiceGrpc.newBlockingStub(notificationChannel);
  }
}
