package com.ashkan.ticketing.report.api;
import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.report.domain.*;
import com.ashkan.ticketing.report.repository.*;
import com.ashkan.ticketing.user.domain.Role;
import com.ashkan.ticketing.user.repository.UserRepository;
import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import org.springframework.data.domain.PageRequest; import org.springframework.http.*; import org.springframework.security.core.Authentication; import org.springframework.web.bind.annotation.*; import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@RestController @RequestMapping("/api/v1/reports") public class ReportScheduleController {
 private final ReportScheduleRepository schedules; private final ReportArchiveRepository archives; private final UserRepository users;
 public ReportScheduleController(ReportScheduleRepository s,ReportArchiveRepository a,UserRepository u){schedules=s;archives=a;users=u;}
 @GetMapping("/schedules") public ApiResponse<List<ScheduleView>> schedules(Authentication a){admin(a);return ApiResponse.success(schedules.findAll().stream().map(ScheduleView::from).toList());}
 @PostMapping("/schedules") public ApiResponse<ScheduleView> create(@Valid @RequestBody CreateSchedule r,Authentication a){admin(a);ReportSchedule s=schedules.save(new ReportSchedule(r.recipientEmail().trim().toLowerCase(Locale.ROOT),r.frequency(),r.lookbackDays(),a.getName()));return ApiResponse.success(ScheduleView.from(s));}
 @PatchMapping("/schedules/{id}") public ApiResponse<ScheduleView> toggle(@PathVariable String id,@RequestBody ToggleRequest r,Authentication a){admin(a);ReportSchedule s=schedules.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));s.setEnabled(r.enabled());return ApiResponse.success(ScheduleView.from(schedules.save(s)));}
 @DeleteMapping("/schedules/{id}") public ApiResponse<Void> delete(@PathVariable String id,Authentication a){admin(a);if(!schedules.existsById(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND);schedules.deleteById(id);return ApiResponse.success(null);}
 @GetMapping("/archives") public ApiResponse<List<ArchiveView>> archives(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,Authentication a){admin(a);return ApiResponse.success(archives.findAllByOrderByGeneratedAtDesc(PageRequest.of(Math.max(0,page),Math.min(100,Math.max(1,size)))).getContent().stream().map(ArchiveView::from).toList());}
 @GetMapping(value="/archives/{id}.csv",produces="text/csv") public ResponseEntity<String> download(@PathVariable String id,Authentication a){admin(a);ReportArchive x=archives.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=ashkan-report-"+x.getId()+".csv").contentType(MediaType.parseMediaType("text/csv; charset=UTF-8")).body(x.getCsvContent());}
 private void admin(Authentication a){if(a==null||users.findByEmailIgnoreCase(a.getName()).map(u->u.getRole()!=Role.ADMIN).orElse(true))throw new ResponseStatusException(HttpStatus.FORBIDDEN);}
 public record CreateSchedule(@NotBlank @Email @Size(max=190) String recipientEmail,@NotNull ReportFrequency frequency,@Min(1) @Max(366) int lookbackDays){} public record ToggleRequest(boolean enabled){}
 public record ScheduleView(String id,String recipientEmail,ReportFrequency frequency,int lookbackDays,boolean enabled,String createdAt,String lastRunAt){static ScheduleView from(ReportSchedule s){return new ScheduleView(s.getId(),s.getRecipientEmail(),s.getFrequency(),s.getLookbackDays(),s.isEnabled(),s.getCreatedAt().toString(),s.getLastRunAt()==null?null:s.getLastRunAt().toString());}}
 public record ArchiveView(String id,String recipientEmail,ReportFrequency frequency,String periodFrom,String periodTo,String generatedAt){static ArchiveView from(ReportArchive a){return new ArchiveView(a.getId(),a.getRecipientEmail(),a.getFrequency(),a.getPeriodFrom().toString(),a.getPeriodTo().toString(),a.getGeneratedAt().toString());}}
}
