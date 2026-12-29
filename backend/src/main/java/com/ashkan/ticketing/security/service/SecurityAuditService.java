package com.ashkan.ticketing.security.service;
import com.ashkan.ticketing.security.domain.SecurityEvent;
import com.ashkan.ticketing.security.repository.SecurityEventRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
@Service
public class SecurityAuditService {
 private final SecurityEventRepository events;
 public SecurityAuditService(SecurityEventRepository events){this.events=events;}
 public void record(String type,String email,HttpServletRequest request,String details){
  String ip=request==null?null:request.getRemoteAddr();
  String agent=request==null?null:request.getHeader("User-Agent");
  events.save(new SecurityEvent(type,email,ip,agent,details));
 }
}
