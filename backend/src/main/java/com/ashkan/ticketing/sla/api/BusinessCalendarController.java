package com.ashkan.ticketing.sla.api;

import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.sla.calendar.BusinessCalendarProperties;
import com.ashkan.ticketing.sla.calendar.BusinessTimeCalculator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/sla/calendar")
public class BusinessCalendarController {
    private final BusinessCalendarProperties config;
    private final BusinessTimeCalculator calculator;
    public BusinessCalendarController(BusinessCalendarProperties config, BusinessTimeCalculator calculator) {
        this.config=config; this.calculator=calculator;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','AGENT')")
    public ApiResponse<CalendarView> get() { return ApiResponse.success(view()); }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CalendarView> update(@Valid @RequestBody CalendarUpdate request) {
        if (!request.end().isAfter(request.start()))
            throw new IllegalArgumentException("ساعت پایان باید بعد از ساعت شروع باشد.");
        if (request.workingDays().isEmpty())
            throw new IllegalArgumentException("حداقل یک روز کاری انتخاب کنید.");
        ZoneId.of(request.zone());
        config.setZone(request.zone());
        config.setStart(request.start());
        config.setEnd(request.end());
        config.setWorkingDays(request.workingDays());
        config.setHolidays(request.holidays());
        return ApiResponse.success(view());
    }

    @GetMapping("/preview")
    @PreAuthorize("hasAnyRole('ADMIN','AGENT')")
    public ApiResponse<Preview> preview(@RequestParam Instant start, @RequestParam long businessMinutes) {
        if (businessMinutes < 0 || businessMinutes > 525600) throw new IllegalArgumentException("مدت زمان نامعتبر است.");
        return ApiResponse.success(new Preview(start, businessMinutes, calculator.addBusinessMinutes(start, businessMinutes)));
    }

    private CalendarView view() {
        return new CalendarView(config.getZone(), config.getStart(), config.getEnd(),
                config.getWorkingDays(), config.getHolidays());
    }

    public record CalendarUpdate(@NotBlank String zone, LocalTime start, LocalTime end,
                                 Set<DayOfWeek> workingDays, Set<LocalDate> holidays) {}
    public record CalendarView(String zone, LocalTime start, LocalTime end,
                               Set<DayOfWeek> workingDays, Set<LocalDate> holidays) {}
    public record Preview(Instant start, long businessMinutes, Instant dueAt) {}
}
