package com.itinerarybuilder.itinerary;

import java.math.BigDecimal;
import java.util.List;

public final class SalesReportDtos {
    private SalesReportDtos() {
    }

    public record StatusTotal(String status, long count, BigDecimal selectedTotal) {
    }

    public record AgentTotal(Long agentId, String agentName, long count, BigDecimal selectedTotal) {
    }

    public record MonthTotal(String month, long count, BigDecimal selectedTotal) {
    }

    public record SalesReportResponse(
            long itineraryCount,
            long clientCount,
            BigDecimal quotedTotal,
            BigDecimal confirmedTotal,
            BigDecimal paidTotal,
            BigDecimal selectedTotal,
            List<StatusTotal> byStatus,
            List<AgentTotal> byAgent,
            List<MonthTotal> byMonth
    ) {
    }
}
