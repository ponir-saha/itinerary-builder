package com.itinerarybuilder.itinerary;

import com.itinerarybuilder.security.CurrentUserService;
import com.itinerarybuilder.user.AppUser;
import com.itinerarybuilder.user.UserRole;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN', 'AGENT')")
public class SalesReportController {
    private final ItineraryRepository itineraries;
    private final CurrentUserService currentUserService;

    public SalesReportController(ItineraryRepository itineraries, CurrentUserService currentUserService) {
        this.itineraries = itineraries;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/sales")
    public SalesReportDtos.SalesReportResponse sales() {
        AppUser current = currentUserService.requireUser();
        List<Itinerary> visible = current.getRole() == UserRole.AGENT
                ? itineraries.findByAgentIdOrderByUpdatedAtDesc(current.getId())
                : itineraries.findAllByOrderByUpdatedAtDesc();
        List<Itinerary> detailed = visible.stream()
                .map(itinerary -> itineraries.findDetailedById(itinerary.getId()).orElseThrow())
                .toList();

        Set<Long> clientIds = detailed.stream().map(itinerary -> itinerary.getClient().getId()).collect(Collectors.toSet());
        BigDecimal selectedTotal = sum(detailed);
        BigDecimal quotedTotal = sumByStatus(detailed, ItineraryStatus.QUOTED);
        BigDecimal confirmedTotal = sumByStatus(detailed, ItineraryStatus.CONFIRMED);
        BigDecimal paidTotal = sumByStatus(detailed, ItineraryStatus.PAID);

        Map<ItineraryStatus, List<Itinerary>> byStatus = detailed.stream()
                .collect(Collectors.groupingBy(Itinerary::getStatus, LinkedHashMap::new, Collectors.toList()));
        List<SalesReportDtos.StatusTotal> statusTotals = byStatus.entrySet().stream()
                .map(entry -> new SalesReportDtos.StatusTotal(entry.getKey().name(), entry.getValue().size(), sum(entry.getValue())))
                .toList();

        Map<Long, List<Itinerary>> byAgent = detailed.stream()
                .collect(Collectors.groupingBy(itinerary -> itinerary.getAgent().getId(), LinkedHashMap::new, Collectors.toList()));
        List<SalesReportDtos.AgentTotal> agentTotals = byAgent.values().stream()
                .map(agentItineraries -> {
                    Itinerary first = agentItineraries.getFirst();
                    return new SalesReportDtos.AgentTotal(
                            first.getAgent().getId(),
                            first.getAgent().getFullName(),
                            agentItineraries.size(),
                            sum(agentItineraries)
                    );
                })
                .sorted(Comparator.comparing(SalesReportDtos.AgentTotal::selectedTotal).reversed())
                .toList();

        Map<String, MonthAccumulator> monthMap = new HashMap<>();
        for (Itinerary itinerary : detailed) {
            YearMonth month = itinerary.getCreatedAt() == null
                    ? YearMonth.now()
                    : YearMonth.from(itinerary.getCreatedAt().atZone(java.time.ZoneOffset.UTC));
            MonthAccumulator accumulator = monthMap.computeIfAbsent(month.toString(), ignored -> new MonthAccumulator());
            accumulator.count++;
            accumulator.total = accumulator.total.add(totalFor(itinerary));
        }
        List<SalesReportDtos.MonthTotal> monthTotals = monthMap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new SalesReportDtos.MonthTotal(entry.getKey(), entry.getValue().count, entry.getValue().total))
                .toList();

        return new SalesReportDtos.SalesReportResponse(
                detailed.size(),
                clientIds.size(),
                quotedTotal,
                confirmedTotal,
                paidTotal,
                selectedTotal,
                statusTotals,
                agentTotals,
                monthTotals
        );
    }

    private BigDecimal sumByStatus(List<Itinerary> itineraries, ItineraryStatus status) {
        return sum(itineraries.stream().filter(itinerary -> itinerary.getStatus() == status).toList());
    }

    private BigDecimal sum(List<Itinerary> itineraries) {
        return itineraries.stream()
                .map(this::totalFor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal totalFor(Itinerary itinerary) {
        ItineraryVersion selected = itinerary.getSelectedVersion();
        if (selected != null) {
            return selected.getSellingTotal();
        }
        return itinerary.getVersions().stream()
                .max(Comparator.comparingInt(ItineraryVersion::getVersionNumber))
                .map(ItineraryVersion::getSellingTotal)
                .orElse(BigDecimal.ZERO);
    }

    private static final class MonthAccumulator {
        private long count;
        private BigDecimal total = BigDecimal.ZERO;
    }
}
