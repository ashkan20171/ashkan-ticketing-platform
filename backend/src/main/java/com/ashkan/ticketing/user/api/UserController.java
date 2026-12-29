package com.ashkan.ticketing.user.api;

import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController @RequestMapping("/api/v1/users")
public class UserController {
    private final UserRepository users; private final PasswordEncoder passwords; private final UserAuditRepository audits;
    public UserController(UserRepository users, PasswordEncoder passwords, UserAuditRepository audits){this.users=users;this.passwords=passwords;this.audits=audits;}
    @GetMapping @PreAuthorize("hasAuthority('USER_READ')") @Transactional(readOnly=true)
    public ApiResponse<List<UserSummary>> list(){return ApiResponse.success(users.findAll().stream().map(this::summary).toList());}
    @GetMapping("/agents") @PreAuthorize("hasAnyRole('ADMIN','AGENT')") @Transactional(readOnly=true)
    public ApiResponse<List<UserSummary>> agents(){return ApiResponse.success(users.findAll().stream().filter(u->u.isEnabled() && u.getRole()!=Role.CUSTOMER).map(this::summary).toList());}
    @PostMapping @PreAuthorize("hasAuthority('USER_CREATE')") @Transactional
    public ApiResponse<UserSummary> create(@Valid @RequestBody CreateUserRequest r){
        String email=r.email().trim().toLowerCase(Locale.ROOT); if(users.existsByEmailIgnoreCase(email)) throw new ResponseStatusException(HttpStatus.CONFLICT,"این ایمیل قبلاً ثبت شده است.");
        User u=users.save(new User(r.fullName(),email,passwords.encode(r.password()),r.role()));
        audits.save(new UserAudit(u.getId(), "system", "USER_CREATED", "Created with role " + r.role().name()));
        return ApiResponse.success(summary(u));
    }
    @PatchMapping("/{id}") @PreAuthorize("hasAuthority('USER_UPDATE')") @Transactional
    public ApiResponse<UserSummary> update(@PathVariable String id,@Valid @RequestBody UpdateUserRequest r, Authentication auth){
        User u=users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"کاربر پیدا نشد."));
        String oldRole=u.getRole().name(); boolean oldEnabled=u.isEnabled();
        if(oldRole.equals("ADMIN") && (r.role()!=Role.ADMIN || !r.enabled()) && users.countByRoleAndEnabledTrue(Role.ADMIN)<=1)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"حداقل یک مدیر فعال باید در سامانه باقی بماند.");
        if (u.getId().equals(users.findByEmailIgnoreCase(auth.getName()).map(User::getId).orElse(""))
                && (!r.enabled() || r.role() != Role.ADMIN))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"مدیر نمی‌تواند حساب یا نقش مدیریتی خودش را غیرفعال کند.");
        u.updateProfile(r.fullName(),r.role(),r.enabled());
        if(!oldRole.equals(u.getRole().name())) audits.save(new UserAudit(u.getId(),auth.getName(),"ROLE_CHANGED",oldRole+" -> "+u.getRole().name()));
        if(oldEnabled!=u.isEnabled()) audits.save(new UserAudit(u.getId(),auth.getName(),"ACCOUNT_STATUS_CHANGED",u.isEnabled()?"enabled":"disabled"));
        if(oldRole.equals(u.getRole().name()) && oldEnabled==u.isEnabled()) audits.save(new UserAudit(u.getId(),auth.getName(),"PROFILE_UPDATED","User profile updated"));
        return ApiResponse.success(summary(u));
    }
    @GetMapping("/{id}/audit") @PreAuthorize("hasAuthority('USER_READ')")
    public ApiResponse<List<UserAuditDto>> audit(@PathVariable String id){
        if(!users.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"کاربر پیدا نشد.");
        return ApiResponse.success(audits.findTop100ByTargetUserIdOrderByCreatedAtDesc(id).stream().map(a->new UserAuditDto(a.getActorEmail(),a.getAction(),a.getDetails(),a.getCreatedAt().toString())).toList());
    }
    @GetMapping("/permissions") @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ApiResponse<Map<String,List<String>>> permissions(){
        Map<String,List<String>> map=new LinkedHashMap<>();
        map.put("ADMIN",Arrays.stream(Permission.values()).map(Enum::name).toList());
        map.put("AGENT",List.of(Permission.TEAM_READ.name(),Permission.TICKET_READ_ALL.name(),Permission.TICKET_ASSIGN.name()));
        map.put("CUSTOMER",List.of()); return ApiResponse.success(map);
    }
    private UserSummary summary(User u){return new UserSummary(u.getId(),u.getFullName(),u.getEmail(),u.getRole(),u.isEnabled(),u.getCreatedAt().toString(),permissionsFor(u.getRole()));}
    private List<String> permissionsFor(Role r){return switch(r){case ADMIN->Arrays.stream(Permission.values()).map(Enum::name).toList();case AGENT->List.of("TEAM_READ","TICKET_READ_ALL","TICKET_ASSIGN");case CUSTOMER->List.of();};}
    public record UserAuditDto(String actorEmail,String action,String details,String createdAt){}
    public record UserSummary(String id,String displayName,String email,Role role,boolean enabled,String createdAt,List<String> permissions){}
    public record CreateUserRequest(@NotBlank @Size(max=120) String fullName,@NotBlank @Email @Size(max=190) String email,@NotBlank @Size(min=10,max=72) String password,@NotNull Role role){}
    public record UpdateUserRequest(@NotBlank @Size(max=120) String fullName,@NotNull Role role,boolean enabled){}
}
