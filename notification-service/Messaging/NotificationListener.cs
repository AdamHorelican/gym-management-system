using System.Text;
using System.Text.Json;
using GymNotification.Dto;
using GymNotification.Service;
using RabbitMQ.Client;
using RabbitMQ.Client.Events;
using RabbitMQ.Client.Exceptions;

namespace GymNotification.Messaging;

public class NotificationListener : BackgroundService
{
    private const string Exchange = "gym.events";
    private const string QueueName = "notification.queue";
    private const string RoutingKey = "#";

    private static readonly JsonSerializerOptions JsonOptions = new JsonSerializerOptions(JsonSerializerDefaults.Web);

    private readonly IServiceScopeFactory scopeFactory;
    private readonly IConfiguration configuration;
    private readonly ILogger<NotificationListener> log;

    private IConnection? connection;
    private IChannel? channel;

    public NotificationListener(IServiceScopeFactory scopeFactory, IConfiguration configuration,
        ILogger<NotificationListener> log)
    {
        this.scopeFactory = scopeFactory;
        this.configuration = configuration;
        this.log = log;
    }

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        ConnectionFactory factory = new ConnectionFactory
        {
            HostName = configuration["RabbitMq:Host"] ?? "localhost",
            Port = int.Parse(configuration["RabbitMq:Port"] ?? "5672"),
            UserName = configuration["RabbitMq:Username"] ?? "guest",
            Password = configuration["RabbitMq:Password"] ?? "guest"
        };

        connection = await ConnectAsync(factory, stoppingToken);
        if (connection == null)
        {
            return;
        }

        channel = await connection.CreateChannelAsync(cancellationToken: stoppingToken);

        await channel.ExchangeDeclareAsync(Exchange, ExchangeType.Topic, durable: true, autoDelete: false,
            cancellationToken: stoppingToken);
        await channel.QueueDeclareAsync(QueueName, durable: true, exclusive: false, autoDelete: false,
            arguments: null, cancellationToken: stoppingToken);
        await channel.QueueBindAsync(QueueName, Exchange, RoutingKey, cancellationToken: stoppingToken);

        await channel.BasicQosAsync(prefetchSize: 0, prefetchCount: 1, global: false, cancellationToken: stoppingToken);

        AsyncEventingBasicConsumer consumer = new AsyncEventingBasicConsumer(channel);
        consumer.ReceivedAsync += OnMessageAsync;
        await channel.BasicConsumeAsync(QueueName, autoAck: false, consumer: consumer, cancellationToken: stoppingToken);
        log.LogInformation("Listening to {Queue} on RabbitMQ {Host}:{Port}", QueueName, factory.HostName, factory.Port);

        try
        {
            await Task.Delay(Timeout.Infinite, stoppingToken);
        }
        catch (OperationCanceledException)
        {
        }
    }

    private async Task OnMessageAsync(object sender, BasicDeliverEventArgs delivery)
    {
        string json = Encoding.UTF8.GetString(delivery.Body.Span);
        log.LogInformation("Received {RoutingKey}: {Json}", delivery.RoutingKey, json);

        NotificationEvent? notificationEvent;
        try
        {
            notificationEvent = JsonSerializer.Deserialize<NotificationEvent>(json, JsonOptions);
        }
        catch (JsonException e)
        {
            notificationEvent = null;
            log.LogWarning("Could not read the event: {Error}", e.Message);
        }

        if (notificationEvent == null)
        {
            await channel!.BasicNackAsync(delivery.DeliveryTag, multiple: false, requeue: false);
            return;
        }

        try
        {
            await using AsyncServiceScope scope = scopeFactory.CreateAsyncScope();
            INotificationService notificationService = scope.ServiceProvider.GetRequiredService<INotificationService>();
            await notificationService.HandleEventAsync(notificationEvent);

            await channel!.BasicAckAsync(delivery.DeliveryTag, multiple: false);
        }
        catch (Exception e)
        {
            log.LogError("Could not handle the event, trying again in 5 seconds: {Error}", e.Message);
            await Task.Delay(TimeSpan.FromSeconds(5));
            await channel!.BasicNackAsync(delivery.DeliveryTag, multiple: false, requeue: true);
        }
    }

    private async Task<IConnection?> ConnectAsync(ConnectionFactory factory, CancellationToken stoppingToken)
    {
        while (!stoppingToken.IsCancellationRequested)
        {
            try
            {
                return await factory.CreateConnectionAsync(stoppingToken);
            }
            catch (BrokerUnreachableException)
            {
                log.LogWarning("RabbitMQ is not running on {Host}:{Port}, trying again in 5 seconds",
                    factory.HostName, factory.Port);
                try
                {
                    await Task.Delay(TimeSpan.FromSeconds(5), stoppingToken);
                }
                catch (OperationCanceledException)
                {
                    return null;
                }
            }
        }
        return null;
    }

    public override async Task StopAsync(CancellationToken cancellationToken)
    {
        await base.StopAsync(cancellationToken);
        if (channel != null)
        {
            await channel.CloseAsync(cancellationToken);
        }
        if (connection != null)
        {
            await connection.CloseAsync(cancellationToken);
        }
    }
}
