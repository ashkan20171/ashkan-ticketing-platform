package com.ashkan.ticketing.sla.calendar;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;
@Entity
@Table(name="sla_holidays",uniqueConstraints=@UniqueConstraint(name="uk_sla_holiday_date",columnNames="holiday_date"))
public class SlaHoliday {
 @Id @Column(length=36,nullable=false,updatable=false) private String id=UUID.randomUUID().toString();
 @Column(name="holiday_date",nullable=false,unique=true) private LocalDate date;
 @Column(nullable=false,length=160) private String name;
 protected SlaHoliday(){}
 public SlaHoliday(LocalDate date,String name){this.date=date;this.name=name;}
 public String getId(){return id;} public LocalDate getDate(){return date;} public String getName(){return name;}
}
