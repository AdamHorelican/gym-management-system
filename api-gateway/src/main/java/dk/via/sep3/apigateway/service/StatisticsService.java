package dk.via.sep3.apigateway.service;

import dk.via.sep3.apigateway.dto.StatisticsDTO;

import java.time.LocalDate;

public interface StatisticsService {
  StatisticsDTO getStatistics(LocalDate from, LocalDate to);
}
