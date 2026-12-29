package com.ashkan.ticketing.sla.calendar;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;
public interface SlaHolidayRepository extends JpaRepository<SlaHoliday,String> {
 boolean existsByDate(LocalDate date);
 Optional<SlaHoliday> findByDate(LocalDate date);
}
