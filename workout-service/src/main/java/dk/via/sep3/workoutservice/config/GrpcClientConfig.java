package dk.via.sep3.workoutservice.config;

import dk.via.sep3.generated.UserServiceGrpc;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.client.GrpcChannelFactory;

@Configuration
public class GrpcClientConfig {
  @Value("${booking.service.grpc.address}")
  private String bookingServiceAddress;

  @Bean
  public UserServiceGrpc.UserServiceBlockingStub userServiceStub(GrpcChannelFactory channels) {
    return UserServiceGrpc.newBlockingStub(channels.createChannel(bookingServiceAddress));
  }
}
