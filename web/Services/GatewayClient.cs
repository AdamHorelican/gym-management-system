using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;

namespace GymWeb.Services;

public class GatewayException(string message, HttpStatusCode status) : Exception(message)
{
    public HttpStatusCode Status { get; } = status;
}

// every failed call throws a GatewayException with the gateway's own message, ready to show to the user
public class GatewayClient(HttpClient http, AuthState auth, ILogger<GatewayClient> logger)
{
    private const string NotAvailable = "The system is not available right now. Please try again later.";

    public Task<T> GetAsync<T>(string url) => SendAsync<T>(HttpMethod.Get, url, null);

    public Task<T> PostAsync<T>(string url, object? body = null) => SendAsync<T>(HttpMethod.Post, url, body);

    public Task<T> PutAsync<T>(string url, object? body = null) => SendAsync<T>(HttpMethod.Put, url, body);

    public Task DeleteAsync(string url) => SendAsync<object?>(HttpMethod.Delete, url, null);

    private async Task<T> SendAsync<T>(HttpMethod method, string url, object? body)
    {
        using var request = new HttpRequestMessage(method, url);
        if (auth.Token != null)
        {
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", auth.Token);
        }
        if (body != null)
        {
            request.Content = JsonContent.Create(body);
        }

        HttpResponseMessage response;
        try
        {
            response = await http.SendAsync(request);
        }
        catch (HttpRequestException e)
        {
            logger.LogWarning(e, "Gateway call {Method} {Url} failed", method, url);
            throw new GatewayException(NotAvailable, HttpStatusCode.ServiceUnavailable);
        }

        using (response)
        {
            if (response.StatusCode == HttpStatusCode.Unauthorized)
            {
                // expired or invalid token: log out, the layout then shows the login page
                auth.Logout();
            }
            if (!response.IsSuccessStatusCode)
            {
                throw new GatewayException(await ReadMessageAsync(response), response.StatusCode);
            }
            if (response.StatusCode == HttpStatusCode.NoContent)
            {
                return default!;
            }
            return (await response.Content.ReadFromJsonAsync<T>())!;
        }
    }

    public static async Task<string> ReadMessageAsync(HttpResponseMessage response)
    {
        try
        {
            var error = await response.Content.ReadFromJsonAsync<ErrorDto>();
            if (!string.IsNullOrWhiteSpace(error?.Message))
            {
                return error.Message;
            }
        }
        catch (Exception)
        {
        }
        return response.StatusCode == HttpStatusCode.ServiceUnavailable
            ? NotAvailable
            : $"Something went wrong ({(int)response.StatusCode}).";
    }

    private record ErrorDto(string? Message);
}
