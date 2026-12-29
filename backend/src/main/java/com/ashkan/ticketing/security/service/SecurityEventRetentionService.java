package com.ashkan.ticketing.security.service;
import com.ashkan.ticketing.security.repository.SecurityEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
@Service
public class SecurityEventRetentionService {
 private final SecurityEventRepository events;
 @Value("${app.security.audit-retention-days:365}") private long retentionDays;
 public SecurityEventRetentionService(SecurityEventRepository events){this.events=events;}
 @Scheduled(cron="${app.security.audit-cleanup-cron:0 20 3 * * *}")
 @Transactional public void cleanup(){
  if(retentionDays<30) return;
  events.deleteAll(events.findAll().stream().filter(e->e.getCreatedAt().isBefore(Instant.now().minusSeconds(retentionDays*86400))).toList());
 }
}
