package com.ashkan.ticketing.report.api;

import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.report.api.ReportDtos.Dashboard;
import com.ashkan.ticketing.report.service.ReportService;
import com.ashkan.ticketing.report.service.ReportExportService;
import com.ashkan.ticketing.ticket.domain.TicketStatus;
import com.ashkan.ticketing.ticket.domain.TicketPriority;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {
    private final ReportService service;
    private final ReportExportService exports;
    public ReportController(ReportService service, ReportExportService exports){this.service=service;this.exports=exports;}
    @GetMapping("/dashboard")
    public ApiResponse<Dashboard> dashboard(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant to, Authentication auth){
        return ApiResponse.success(service.dashboard(from,to,auth));
    }
    @GetMapping(value="/tickets.csv",produces="text/csv")
    public ResponseEntity<String> export(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant to, Authentication auth){
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=ashkan-tickets.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8")).body(service.exportCsv(from,to,auth));
    }
    @GetMapping(value="/tickets.xlsx",produces="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> exportExcel(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required=false) TicketStatus status,@RequestParam(required=false) TicketPriority priority,
            @RequestParam(required=false) String assigneeId,Authentication auth){
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=ashkan-tickets.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(exports.excel(from,to,status,priority,assigneeId,auth));
    }
    @GetMapping(value="/tickets.pdf",produces=MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportPdf(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required=false) TicketStatus status,@RequestParam(required=false) TicketPriority priority,
            @RequestParam(required=false) String assigneeId,Authentication auth){
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=ashkan-tickets.pdf")
                .contentType(MediaType.APPLICATION_PDF).body(exports.pdf(from,to,status,priority,assigneeId,auth));
    }

}
