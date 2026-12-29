package com.ashkan.ticketing.auth.service;
import com.ashkan.ticketing.auth.api.AuthDtos.*;
import com.ashkan.ticketing.auth.domain.PasswordResetToken;
import com.ashkan.ticketing.auth.repository.PasswordResetTokenRepository;
import com.ashkan.ticketing.security.service.SecurityAuditService;
import com.ashkan.ticketing.user.domain.User;
import com.ashkan.ticketing.user.repository.RefreshTokenRepository;
import com.ashkan.ticketing.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
@Service
public class AccountSecurityService {
 private final UserRepository users; private final PasswordResetTokenRepository resets;
 private final RefreshTokenRepository sessions; private final PasswordEncoder encoder;
 private final JavaMailSender mail; private final SecurityAuditService audit;
 private final String resetBaseUrl,from; private final SecureRandom random=new SecureRandom();
 public AccountSecurityService(UserRepository users,PasswordResetTokenRepository resets,RefreshTokenRepository sessions,
  PasswordEncoder encoder,JavaMailSender mail,SecurityAuditService audit,
  @Value("${app.security.reset-url:http://localhost:5173/reset-password}") String resetBaseUrl,
  @Value("${spring.mail.username:no-reply@example.com}") String from){
  this.users=users;this.resets=resets;this.sessions=sessions;this.encoder=encoder;this.mail=mail;this.audit=audit;this.resetBaseUrl=resetBaseUrl;this.from=from;
 }
 @Transactional public void changePassword(String email,ChangePasswordRequest request,HttpServletRequest http){
  User user=users.findByEmailIgnoreCase(email).orElseThrow();
  if(!encoder.matches(request.currentPassword(),user.getPasswordHash()))throw new BadCredentialsException("رمز عبور فعلی صحیح نیست.");
  user.changePassword(encoder.encode(request.newPassword()));user.resetFailedLogins();
  sessions.findByUserIdOrderByCreatedAtDesc(user.getId()).forEach(t->t.revoke());
  audit.record("PASSWORD_CHANGED",email,http,"Password changed; refresh sessions revoked");
 }
 @Transactional public void requestReset(String email,HttpServletRequest http){
  users.findByEmailIgnoreCase(email.trim().toLowerCase()).filter(User::isEnabled).ifPresent(user->{
   resets.deleteByUserId(user.getId());byte[] bytes=new byte[32];random.nextBytes(bytes);
   String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
   resets.save(new PasswordResetToken(user,hash(raw),Instant.now().plusSeconds(900)));
   String link=resetBaseUrl+(resetBaseUrl.contains("?")?"&":"?")+"token="+raw;
   SimpleMailMessage msg=new SimpleMailMessage();msg.setFrom(from);msg.setTo(user.getEmail());
   msg.setSubject("Reset your Ashkan Ticketing password");
   msg.setText("A password reset was requested. This link expires in 15 minutes:\n"+link+"\nIgnore this email if you did not request it.");
   mail.send(msg);audit.record("PASSWORD_RESET_REQUESTED",user.getEmail(),http,"Reset email dispatched");
  });
 }
 @Transactional public void resetPassword(ResetPasswordRequest request,HttpServletRequest http){
  PasswordResetToken token=resets.findByTokenHash(hash(request.token())).orElseThrow(()->new BadCredentialsException("لینک بازیابی نامعتبر یا منقضی شده است."));
  if(!token.isValid())throw new BadCredentialsException("لینک بازیابی نامعتبر یا منقضی شده است.");
  User user=token.getUser();user.changePassword(encoder.encode(request.newPassword()));user.resetFailedLogins();
  token.markUsed();sessions.findByUserIdOrderByCreatedAtDesc(user.getId()).forEach(t->t.revoke());
  resets.deleteByUserId(user.getId());audit.record("PASSWORD_RESET_COMPLETED",user.getEmail(),http,"Password reset completed; sessions revoked");
 }
 private String hash(String raw){try{return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
