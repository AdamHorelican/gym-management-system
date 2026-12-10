using GymWeb.Models;

namespace GymWeb.Services;

public interface IStatisticsService
{
    Task<StatisticsDto> GetStatisticsAsync(DateTime from, DateTime to);
}
