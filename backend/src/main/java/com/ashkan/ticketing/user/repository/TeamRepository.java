package com.ashkan.ticketing.user.repository;
import com.ashkan.ticketing.user.domain.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TeamRepository extends JpaRepository<Team,String> { boolean existsByNameIgnoreCase(String name); List<Team> findAllByOrderByNameAsc(); }
