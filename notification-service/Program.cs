using GymNotification.Data;
using GymNotification.Grpc;
using GymNotification.Messaging;
using GymNotification.Repository;
using GymNotification.Service;
using Microsoft.EntityFrameworkCore;

WebApplicationBuilder builder = WebApplication.CreateBuilder(args);

// dependency injection: the container creates the classes and passes them in through the constructors
builder.Services.AddGrpc();
builder.Services.AddDbContext<NotificationDbContext>(options =>
    options.UseNpgsql(builder.Configuration.GetConnectionString("NotificationDb")));
builder.Services.AddScoped<INotificationRepository, NotificationRepository>();
builder.Services.AddScoped<INotificationService, NotificationServiceImpl>();
builder.Services.AddSingleton<IEmailSender, SmtpEmailSender>();
// the RabbitMQ subscriber runs in the background
builder.Services.AddHostedService<NotificationListener>();

WebApplication app = builder.Build();

// create the database and the notifications table if they do not exist yet
using (IServiceScope scope = app.Services.CreateScope())
{
    scope.ServiceProvider.GetRequiredService<NotificationDbContext>().Database.EnsureCreated();
}

// the gRPC server for the API Gateway
app.MapGrpcService<GrpcNotificationServer>();

app.Run();
