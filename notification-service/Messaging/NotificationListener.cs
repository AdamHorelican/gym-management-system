using System.Text;
using System.Text.Json;
using GymNotification.Dto;
using GymNotification.Service;
using RabbitMQ.Client;
using RabbitMQ.Client.Events;
using RabbitMQ.Client.Exceptions;

namespace GymNotification.Messaging;

// the RabbitMQ subscriber: it runs in the background for as long as the service runs
// steps as in the PRO3 slides: ConnectionFactory -> Connection -> Channel -> declare -> consume (asynchronously)
public class NotificationListener : BackgroundService
{
    // the same names as in the Booking Service's RabbitConfig.java
    private const string Exchange = "gym.events";
    private const string QueueName = "notification.queue";
    private const string RoutingKey = "#";   // "#" = every event

    // the Java services send camelCase JSON, for example "memberId"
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
        // 1. the ConnectionFactory knows where RabbitMQ runs
        ConnectionFactory factory = new ConnectionFactory
        {
            HostName = configuration["RabbitMq:Host"] ?? "localhost",
            Port = int.Parse(configuration["RabbitMq:Port"] ?? "5672"),
            UserName = configuration["RabbitMq:Username"] ?? "guest",
            Password = configuration["RabbitMq:Password"] ?? "guest"
        };

        // 2. the Connection; try again every 5 seconds until RabbitMQ is running
        connection = await ConnectAsync(factory, stoppingToken);
        if (connection == null)
        {
            return;   // the service is stopping
        }

        // 3. the Channel is the logical connection we send all commands through
        channel = await connection.CreateChannelAsync(cancellationToken: stoppingToken);

        // 4. declare the exchange, the queue and the binding exactly like the Java side does
        //    (durable, so the events wait in the queue while this service is down)
        await channel.ExchangeDeclareAsync(Exchange, ExchangeType.Topic, durable: true, autoDelete: false,
            cancellationToken: stoppingToken);
        await channel.QueueDeclareAsync(QueueName, durable: true, exclusive: false, autoDelete: false,
            arguments: null, cancellationToken: stoppingToken);
        await channel.QueueBindAsync(QueueName, Exchange, RoutingKey, cancellationToken: stoppingToken);

        // take one message at a time
        await channel.BasicQosAsync(prefetchSize: 0, prefetchCount: 1, global: false, cancellationToken: stoppingToken);

        // 5. consume asynchronously: OnMessageAsync is called every time a message arrives
        AsyncEventingBasicConsumer consumer = new AsyncEventingBasicConsumer(channel);
        consumer.ReceivedAsync += OnMessageAsync;
        // autoAck false: we confirm a message ourselves, only after it is saved, so no event is lost
        await channel.BasicConsumeAsync(QueueName, autoAck: false, consumer: consumer, cancellationToken: stoppingToken);
        log.LogInformation("Listening to {Queue} on RabbitMQ {Host}:{Port}", QueueName, factory.HostName, factory.Port);

        // keep running until the service is stopped
        try
        {
            await Task.Delay(Timeout.Infinite, stoppingToken);
        }
        catch (OperationCanceledException)
        {
            // the service is stopping
        }
    }

    // one event arrived from RabbitMQ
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
            // a broken message would fail every time, so it is removed instead of sent again
            await channel!.BasicNackAsync(delivery.DeliveryTag, multiple: false, requeue: false);
            return;
        }

        try
        {
            // the service and the database are "scoped", so we create a new scope for every message
            await using AsyncServiceScope scope = scopeFactory.CreateAsyncScope();
            INotificationService notificationService = scope.ServiceProvider.GetRequiredService<INotificationService>();
            await notificationService.HandleEventAsync(notificationEvent);

            // saved: now RabbitMQ can delete the message
            await channel!.BasicAckAsync(delivery.DeliveryTag, multiple: false);
        }
        catch (Exception e)
        {
            // for example the database is down: put the message back in the queue and try again later
            log.LogError("Could not handle the event, trying again in 5 seconds: {Error}", e.Message);
            await Task.Delay(TimeSpan.FromSeconds(5));
            await channel!.BasicNackAsync(delivery.DeliveryTag, multiple: false, requeue: true);
        }
    }

    // connect to RabbitMQ, and try again every 5 seconds if it is not running yet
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

    // close the channel and the connection when the service stops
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
