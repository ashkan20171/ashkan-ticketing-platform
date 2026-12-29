package com.ashkan.ticketing.report.service;
import com.ashkan.ticketing.report.domain.*;
import com.ashkan.ticketing.report.repository.*;
import com.ashkan.ticketing.user.repository.UserRepository;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
@Service public class ReportSchedulingService {
 private final ReportScheduleRepository schedules; private final ReportArchiveRepository archives; private final ReportDeliveryAttemptRepository attempts; private final ReportService reports; private final UserRepository users; private final JavaMailSender mail; private final String fromAddress;
 public ReportSchedulingService(ReportScheduleRepository s,ReportArchiveRepository a,ReportDeliveryAttemptRepository d,ReportService r,UserRepository u,JavaMailSender m,@Value("${app.reports.from-address:no-reply@example.com}") String from){schedules=s;archives=a;attempts=d;reports=r;users=u;mail=m;fromAddress=from;}
 @Scheduled(fixedDelayString="${app.reports.scan-interval-ms:60000}") public void dispatchDueReports(){for(ReportSchedule s:schedules.findByEnabledTrueOrderByCreatedAtAsc()){if(isDue(s)){long started=System.nanoTime();try{String archiveId=generateAndSend(s);recordAttempt(s,ReportDeliveryAttempt.Status.SUCCESS,archiveId,null,(System.nanoTime()-started)/1_000_000);}catch(Exception ex){org.slf4j.LoggerFactory.getLogger(getClass()).error("Scheduled report failed for schedule {}",s.getId(),ex);recordAttempt(s,ReportDeliveryAttempt.Status.FAILED,null,safeMessage(ex),(System.nanoTime()-started)/1_000_000);}}}}
 private boolean isDue(ReportSchedule s){Instant last=s.getLastRunAt();if(last==null)return true;ZonedDateTime now=ZonedDateTime.now(ZoneOffset.UTC),prev=last.atZone(ZoneOffset.UTC);return switch(s.getFrequency()){case DAILY->!prev.toLocalDate().equals(now.toLocalDate());case WEEKLY->prev.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)!=now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)||prev.getYear()!=now.getYear();case MONTHLY->prev.getYear()!=now.getYear()||prev.getMonth()!=now.getMonth();};}
 @Transactional public String generateAndSend(ReportSchedule s){Instant to=Instant.now(),from=to.minus(s.getLookbackDays(),java.time.temporal.ChronoUnit.DAYS);var actor=users.findByEmailIgnoreCase(s.getCreatedBy()).orElseThrow();var auth=new UsernamePasswordAuthenticationToken(actor.getEmail(),"scheduled-report",AuthorityUtils.createAuthorityList("ROLE_"+actor.getRole().name()));String csv=reports.exportCsv(from,to,auth);ReportArchive archive=archives.save(new ReportArchive(s.getRecipientEmail(),s.getFrequency(),from,to,csv));SimpleMailMessage msg=new SimpleMailMessage();msg.setFrom(fromAddress);msg.setTo(s.getRecipientEmail());msg.setSubject("گزارش زمان‌بندی‌شده Ashkan Ticketing");msg.setText("گزارش تیکت‌ها برای بازه "+from+" تا "+to+" در آرشیو سیستم ذخیره شد. شناسه آرشیو: "+archive.getId()+"\nبرای دریافت فایل CSV به پنل آرشیو گزارش‌ها مراجعه کنید.");mail.send(msg);s.markRun(to);schedules.save(s);return archive.getId();}
 @Transactional(propagation=org.springframework.transaction.annotation.Propagation.REQUIRES_NEW) public void recordAttempt(ReportSchedule schedule,ReportDeliveryAttempt.Status status,String archiveId,String error,long durationMs){attempts.save(new ReportDeliveryAttempt(schedule.getId(),schedule.getRecipientEmail(),status,archiveId,error,durationMs));}
 private String safeMessage(Exception ex){String message=ex.getMessage();return message==null?ex.getClass().getSimpleName():message.replaceAll("[\r\n\t]"," ");}
}
