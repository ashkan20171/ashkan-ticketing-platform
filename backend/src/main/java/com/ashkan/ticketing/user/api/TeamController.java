package com.ashkan.ticketing.user.api;

import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.user.domain.*;
import com.ashkan.ticketing.user.repository.*;
import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.transaction.annotation.Transactional; import org.springframework.web.bind.annotation.*; import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController @RequestMapping("/api/v1/teams") @PreAuthorize("hasRole('ADMIN')")
public class TeamController {
 private final TeamRepository teams; private final UserRepository users;
 public TeamController(TeamRepository teams,UserRepository users){this.teams=teams;this.users=users;}
 @GetMapping @Transactional(readOnly=true) public ApiResponse<List<TeamDto>> list(){return ApiResponse.success(teams.findAllByOrderByNameAsc().stream().map(this::dto).toList());}
 @PostMapping @Transactional public ApiResponse<TeamDto> create(@Valid @RequestBody TeamRequest r){if(teams.existsByNameIgnoreCase(r.name()))throw new ResponseStatusException(HttpStatus.CONFLICT,"نام تیم تکراری است.");return ApiResponse.success(dto(teams.save(new Team(r.name(),r.description()))));}
 @PatchMapping("/{id}") @Transactional public ApiResponse<TeamDto> update(@PathVariable String id,@Valid @RequestBody TeamRequest r){Team t=find(id);t.update(r.name(),r.description());return ApiResponse.success(dto(t));}
 @PutMapping("/{id}/members/{userId}") @Transactional public ApiResponse<TeamDto> addMember(@PathVariable String id,@PathVariable String userId){Team t=find(id);User u=users.findById(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"کاربر پیدا نشد."));if(u.getRole()==Role.CUSTOMER)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"فقط کارشناس یا مدیر می‌تواند عضو تیم شود.");t.addMember(u);return ApiResponse.success(dto(t));}
 @DeleteMapping("/{id}/members/{userId}") @Transactional public ApiResponse<TeamDto> removeMember(@PathVariable String id,@PathVariable String userId){Team t=find(id);users.findById(userId).ifPresent(t::removeMember);return ApiResponse.success(dto(t));}
 @DeleteMapping("/{id}") @Transactional public ApiResponse<Void> delete(@PathVariable String id){teams.delete(find(id));return ApiResponse.success(null);}
 private Team find(String id){return teams.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"تیم پیدا نشد."));}
 private TeamDto dto(Team t){return new TeamDto(t.getId(),t.getName(),t.getDescription(),t.getMembers().stream().map(u->new Member(u.getId(),u.getFullName(),u.getEmail(),u.getRole())).toList());}
 public record TeamRequest(@NotBlank @Size(max=100) String name,@Size(max=500) String description){}
 public record Member(String id,String fullName,String email,Role role){} public record TeamDto(String id,String name,String description,List<Member> members){}
}
