package com.ashkan.ticketing.sla.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="sla_monitor_settings")
public class SlaMonitorSettings {
    @Id @Column(length=32, nullable=false) private String id="global";
    @Column(nullable=false) private boolean enabled=true;
    @Column(nullable=false) private Instant updatedAt=Instant.now();
    public SlaMonitorSettings() {}
    public boolean isEnabled(){ return enabled; }
    public Instant getUpdatedAt(){ return updatedAt; }
    public void setEnabled(boolean enabled){ this.enabled=enabled; this.updatedAt=Instant.now(); }
}
