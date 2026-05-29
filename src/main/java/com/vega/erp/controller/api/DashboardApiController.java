package com.vega.erp.controller.api;

import com.vega.erp.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardApiController {

    private final DashboardService dashboardService;

    public DashboardApiController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getDashboardMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("totalParties", dashboardService.getTotalParties());
        metrics.put("totalItems", dashboardService.getTotalItems());
        metrics.put("totalInvoices", dashboardService.getTotalInvoices());
        metrics.put("todaySales", dashboardService.getTodaySales());
        
        return ResponseEntity.ok(metrics);
    }
}
