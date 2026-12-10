using System.Net.Http.Json;
using GymWeb.Models;

namespace GymWeb.Services;

// one per browser tab (Blazor Server circuit); the token stays on the server and never reaches the browser
public class AuthState(IHttpClientFactory httpFactory)
{
    public AppUser? User { get; private set; }
    public string? Token { get; private set; }
    public DateTimeOffset? ExpiresAt { get; private set; }

    public bool IsLoggedIn => User != null && Token != null && ExpiresAt > DateTimeOffset.UtcNow;

    public event Action? Changed;

    public string Home => User?.Role switch
    {
        Role.Trainer => "/trainer/classes",
        Role.Admin => "/admin/users",
        _ => "/classes"
    };

    public async Task<string?> LoginAsync(string email, string password)
    {
        if (string.IsNullOrWhiteSpace(email) || string.IsNullOrWhiteSpace(password))
        {
            return "Enter your email and password.";
        }
        try
        {
            var http = httpFactory.CreateClient("gateway");
            var response = await http.PostAsJsonAsync("/api/v1/auth/login", new { email = email.Trim(), password });
            if (!response.IsSuccessStatusCode)
            {
                return await GatewayClient.ReadMessageAsync(response);
            }
            var login = await response.Content.ReadFromJsonAsync<LoginResponse>();
            if (login == null)
            {
                return "Something went wrong. Please try again.";
            }
            Token = login.Token;
            ExpiresAt = login.ExpiresAt;
            User = new AppUser
            {
                Id = login.UserId,
                FirstName = login.Name,
                Role = Enum.TryParse<Role>(login.Role, true, out var role) ? role : Role.Member,
                Active = true
            };
            Changed?.Invoke();
            return null;
        }
        catch (HttpRequestException)
        {
            return "The system is not available right now. Please try again later.";
        }
    }

    public void Refresh(AppUser u) => User = u;

    public void Logout()
    {
        User = null;
        Token = null;
        ExpiresAt = null;
        Changed?.Invoke();
    }
}
