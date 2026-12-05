package com.realestate.backend.controller;

import com.realestate.backend.dto.ReportDTO;
import com.realestate.backend.entity.enums.ReportStatus;
import com.realestate.backend.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@CrossOrigin(originPatterns = "*", allowCredentials = "true")
public class ReportController {

    private final ReportService reportService;

    public record UserReportRequest(Long userId, String reason) {}

    @PostMapping("/user")
    public ResponseEntity<?> reportUser(@RequestBody UserReportRequest request, Authentication authentication) {
        try { return ResponseEntity.status(HttpStatus.CREATED).body(reportService.createUserReport(request.userId(), request.reason(), authentication.getName())); }
        catch (IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("message", e.getMessage())); }
    }

    @PostMapping
    public ResponseEntity<?> createReport(@RequestBody ReportDTO reportDTO, Authentication authentication) {
        try {
            ReportDTO created = reportService.createListingReport(reportDTO, authentication.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @GetMapping
    public ResponseEntity<List<ReportDTO>> getAllReports() {
        return ResponseEntity.ok(reportService.getAllReports());
    }

    @GetMapping("/all")
    public ResponseEntity<List<ReportDTO>> getAllReportsAdmin() {
        return ResponseEntity.ok(reportService.getAllReports());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ReportDTO> updateReportStatus(
            @PathVariable Long id,
            @RequestParam("status") ReportStatus status) {
        try {
            return ResponseEntity.ok(reportService.updateReportStatus(id, status));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
