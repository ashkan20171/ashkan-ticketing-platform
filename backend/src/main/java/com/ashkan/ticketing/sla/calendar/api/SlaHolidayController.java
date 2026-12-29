package com.ashkan.ticketing.sla.calendar;
import com.ashkan.ticketing.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
@RestController @RequestMapping("/api/v1/sla/holidays")
public class SlaHolidayController {
 private final SlaHolidayRepository holidays;
 public SlaHolidayController(SlaHolidayRepository holidays){this.holidays=holidays;}
 @GetMapping @PreAuthorize("hasAnyRole('ADMIN','AGENT')")
 public ApiResponse<List<HolidayView>> list(){return ApiResponse.success(holidays.findAll().stream().map(HolidayView::from).toList());}
 @PostMapping @PreAuthorize("hasRole('ADMIN')")
 public ApiResponse<HolidayView> add(@Valid @RequestBody HolidayRequest r){
  if(holidays.existsByDate(r.date())) throw new IllegalArgumentException("این تاریخ قبلاً ثبت شده است.");
  return ApiResponse.success(HolidayView.from(holidays.save(new SlaHoliday(r.date(),r.name().trim()))));
 }
 @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
 public ApiResponse<Void> delete(@PathVariable String id){holidays.delete(holidays.findById(id).orElseThrow(()->new IllegalArgumentException("تعطیلی پیدا نشد.")));return ApiResponse.success(null);}
 public record HolidayRequest(@NotNull LocalDate date,@NotBlank String name){}
 public record HolidayView(String id,LocalDate date,String name){static HolidayView from(SlaHoliday h){return new HolidayView(h.getId(),h.getDate(),h.getName());}}
}
