package com.ashkan.ticketing.sla.calendar;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.time.*;
import java.util.Set;

@Component
@ConfigurationProperties(prefix = "app.sla.business-calendar")
public class BusinessCalendarProperties {
    private String zone = "Europe/Amsterdam";
    private LocalTime start = LocalTime.of(9, 0);
    private LocalTime end = LocalTime.of(17, 0);
    private Set<DayOfWeek> workingDays = Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
    private Set<LocalDate> holidays = Set.of();

    public String getZone(){ return zone; }
    public void setZone(String zone){ this.zone=zone; }
    public LocalTime getStart(){ return start; }
    public void setStart(LocalTime start){ this.start=start; }
    public LocalTime getEnd(){ return end; }
    public void setEnd(LocalTime end){ this.end=end; }
    public Set<DayOfWeek> getWorkingDays(){ return workingDays; }
    public void setWorkingDays(Set<DayOfWeek> workingDays){ this.workingDays=workingDays; }
    public Set<LocalDate> getHolidays(){ return holidays; }
    public void setHolidays(Set<LocalDate> holidays){ this.holidays=holidays; }
    public ZoneId zoneId(){ return ZoneId.of(zone); }
}
