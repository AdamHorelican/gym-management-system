using GymWeb.Models;

namespace GymWeb.Services;

public class GatewayStatisticsService(GatewayClient api) : IStatisticsService
{
    public Task<StatisticsDto> GetStatisticsAsync(DateTime from, DateTime to) =>
        api.GetAsync<StatisticsDto>($"/api/v1/statistics?from={ApiDates.ToApi(from)}&to={ApiDates.ToApi(to)}");
}
