package com.ashkan.ticketing.user.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "support_teams", uniqueConstraints = @UniqueConstraint(name="uk_support_team_name", columnNames="name"))
public class Team {
    @Id @Column(length=36, nullable=false, updatable=false) private String id = UUID.randomUUID().toString();
    @Column(nullable=false, length=100) private String name;
    @Column(length=500) private String description;
    @ManyToMany(fetch=FetchType.LAZY)
    @JoinTable(name="support_team_members", joinColumns=@JoinColumn(name="team_id"), inverseJoinColumns=@JoinColumn(name="user_id"))
    private Set<User> members = new LinkedHashSet<>();
    @Column(nullable=false, updatable=false) private Instant createdAt = Instant.now();
    protected Team() {}
    public Team(String name, String description) { this.name=name.trim(); this.description=description; }
    public void update(String name, String description) { if(name!=null && !name.isBlank()) this.name=name.trim(); this.description=description; }
    public void addMember(User user) { members.add(user); }
    public void removeMember(User user) { members.remove(user); }
    public String getId(){return id;} public String getName(){return name;} public String getDescription(){return description;}
    public Set<User> getMembers(){return members;} public Instant getCreatedAt(){return createdAt;}
}
