package com.ashkan.ticketing.auth.security;

import com.ashkan.ticketing.user.repository.UserRepository;
import com.ashkan.ticketing.user.domain.Role;
import com.ashkan.ticketing.user.domain.Permission;
import java.util.ArrayList;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    private final UserRepository users;

    public DatabaseUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var user = users.findByEmailIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
        if (user.getRole() == Role.ADMIN) {
            for (Permission permission : Permission.values()) authorities.add(new SimpleGrantedAuthority(permission.name()));
        } else if (user.getRole() == Role.AGENT) {
            authorities.add(new SimpleGrantedAuthority(Permission.TEAM_READ.name()));
            authorities.add(new SimpleGrantedAuthority(Permission.TICKET_READ_ALL.name()));
            authorities.add(new SimpleGrantedAuthority(Permission.TICKET_ASSIGN.name()));
        }
        return User.withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities(authorities)
                .disabled(!user.isEnabled())
                .build();
    }
}
