package dk.via.sep3.bookingservice.controller;

import dk.via.sep3.bookingservice.exception.GymException;
import dk.via.sep3.bookingservice.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@CrossOrigin("*")
// REST controller for the statistics (for testing; the gateway uses gRPC)
@RestController
@RequestMapping("/api/v1/statistics")
@Tag(name = "Statistics", description = "Per class type for a period")
public class StatisticsController {
  private final StatisticsService statisticsService;

  @Autowired
  public StatisticsController(StatisticsService statisticsService) {
    this.statisticsService = statisticsService;
  }

  @Operation(summary = "Get the statistics", description = "Classes that took place between two dates, most popular first")
  @GetMapping("")
  public ResponseEntity<?> getStatistics(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    try {
      return ResponseEntity.ok(statisticsService.getStatistics(from, to));
    } catch (GymException e) {
      return ResponseEntity.status(e.getHttpStatus()).body(e.getMessage());
    }
  }
}
