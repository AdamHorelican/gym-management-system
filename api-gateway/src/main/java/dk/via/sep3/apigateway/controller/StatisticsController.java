package dk.via.sep3.apigateway.controller;

import dk.via.sep3.apigateway.service.StatisticsService;
import org.springframework.format.annotation.DateTimeFormat;
import dk.via.sep3.apigateway.security.AuthInterceptor;
import dk.via.sep3.apigateway.security.CurrentUser;
import dk.via.sep3.apigateway.security.RequiresRole;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static dk.via.sep3.apigateway.exception.GrpcErrorMapper.created;
import static dk.via.sep3.apigateway.exception.GrpcErrorMapper.noContent;
import static dk.via.sep3.apigateway.exception.GrpcErrorMapper.ok;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/statistics")
@RequiresRole("ADMIN")
public class StatisticsController {
  private final StatisticsService statisticsService;

  @Autowired
  public StatisticsController(StatisticsService statisticsService) {
    this.statisticsService = statisticsService;
  }

  // without dates: the current month
  @GetMapping({"", "/"})
  public ResponseEntity<?> getStatistics(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    LocalDate start = from != null ? from : LocalDate.now().withDayOfMonth(1);
    LocalDate end = to != null ? to : start.withDayOfMonth(start.lengthOfMonth());
    return ok(() -> statisticsService.getStatistics(start, end));
  }
}
