using System.Globalization;
using GymWeb.Components;
using GymWeb.Services;

CultureInfo.DefaultThreadCurrentCulture = new CultureInfo("en-GB");
CultureInfo.DefaultThreadCurrentUICulture = new CultureInfo("en-GB");

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddRazorComponents().AddInteractiveServerComponents();

// the API gateway; Blazor Server calls it from the server, so CORS does not matter
var gatewayUrl = new Uri(builder.Configuration["Gateway:BaseUrl"] ?? "http://localhost:8080");
// the gateway (Tomcat) closes idle connections after 60 s; dropping ours sooner stops .NET from reusing a closed one
static HttpMessageHandler GatewayHandler() =>
    new SocketsHttpHandler { PooledConnectionIdleTimeout = TimeSpan.FromSeconds(20) };
builder.Services.AddHttpClient("gateway", c => c.BaseAddress = gatewayUrl)
    .ConfigurePrimaryHttpMessageHandler(GatewayHandler);
builder.Services.AddHttpClient<GatewayClient>(c => c.BaseAddress = gatewayUrl)
    .ConfigurePrimaryHttpMessageHandler(GatewayHandler);
builder.Services.AddScoped<AuthState>();
builder.Services.AddScoped<IMemberService, GatewayMemberService>();
builder.Services.AddScoped<IClassService, GatewayClassService>();
builder.Services.AddScoped<IUserService, GatewayUserService>();
builder.Services.AddScoped<IWorkoutService, GatewayWorkoutService>();
builder.Services.AddScoped<INotificationService, GatewayNotificationService>();
builder.Services.AddScoped<IStatisticsService, GatewayStatisticsService>();

var app = builder.Build();

app.UseStaticFiles();
app.UseAntiforgery();
app.MapRazorComponents<App>().AddInteractiveServerRenderMode();

app.Run();
