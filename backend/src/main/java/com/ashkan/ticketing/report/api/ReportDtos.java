package com.ashkan.ticketing.report.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class ReportDtos {
    private ReportDtos() {}
    public record Dashboard(Instant from, Instant to, long total, long open, long overdue,
                            double averageResolutionHours, double averageFirstResponseHours,
                            Map<String, Long> byStatus, Map<String, Long> byPriority,
                            List<AgentPerformance> agents, List<DailyCount> daily) {}
    public record AgentPerformance(String userId, String name, long assigned, long resolved) {}
    public record DailyCount(String date, long count) {}
}
