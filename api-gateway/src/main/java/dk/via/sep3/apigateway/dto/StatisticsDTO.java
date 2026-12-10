package dk.via.sep3.apigateway.dto;

import java.util.List;

// the summary at the top of the page and the table per class type (most popular first)
public record StatisticsDTO(String mostPopular, int totalBookings, int attendanceRate, int averageAge,
    List<ClassTypeStatisticsDTO> classTypes) {
}
