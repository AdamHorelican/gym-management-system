using System.Globalization;
using GymWeb.Components;
using GymWeb.Services;

CultureInfo.DefaultThreadCurrentCulture = new CultureInfo("en-GB");
CultureInfo.DefaultThreadCurrentUICulture = new CultureInfo("en-GB");

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddRazorComponents().AddInteractiveServerComponents();

// the API gateway; Blazor Server calls it from the server, so CORS does not matter
var gatewayUrl = new Uri(builder.Configuration["Gateway:BaseUrl"] ?? "http://localhost:8080");
builder.Services.AddHttpClient("gateway", c => c.BaseAddress = gatewayUrl);
builder.Services.AddHttpClient<GatewayClient>(c => c.BaseAddress = gatewayUrl);
builder.Services.AddScoped<AuthState>();

// TODO: pages that are not connected to the gateway yet still use the in-memory mock
builder.Services.AddSingleton<IGymService, MockGymService>();
builder.Services.AddSingleton<IUserService, MockUserService>();

var app = builder.Build();

app.UseStaticFiles();
app.UseAntiforgery();
app.MapRazorComponents<App>().AddInteractiveServerRenderMode();

app.Run();
