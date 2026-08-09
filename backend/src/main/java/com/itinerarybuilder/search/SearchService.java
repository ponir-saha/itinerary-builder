package com.itinerarybuilder.search;

import com.itinerarybuilder.catalog.CatalogDtos;
import com.itinerarybuilder.catalog.CatalogService;
import com.itinerarybuilder.client.ClientDtos;
import com.itinerarybuilder.client.ClientService;
import com.itinerarybuilder.itinerary.ItineraryDtos;
import com.itinerarybuilder.itinerary.ItineraryService;
import com.itinerarybuilder.security.CurrentUserService;
import com.itinerarybuilder.user.UserRole;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class SearchService {
    private static final int MAX_LIMIT = 20;
    private static final Duration CATALOG_CACHE_TTL = Duration.ofSeconds(30);

    private final CatalogService catalogService;
    private final ClientService clientService;
    private final ItineraryService itineraryService;
    private final CurrentUserService currentUserService;
    private final OpenSearchSuggestionClient openSearchClient;
    private final Map<String, CachedCatalogDocuments> catalogDocumentsCache = new ConcurrentHashMap<>();

    private record CachedCatalogDocuments(List<SearchDtos.SearchDocument> documents, Instant fetchedAt) {
    }

    public SearchService(
            CatalogService catalogService,
            ClientService clientService,
            ItineraryService itineraryService,
            CurrentUserService currentUserService,
            OpenSearchSuggestionClient openSearchClient
    ) {
        this.catalogService = catalogService;
        this.clientService = clientService;
        this.itineraryService = itineraryService;
        this.currentUserService = currentUserService;
        this.openSearchClient = openSearchClient;
    }

    @Transactional
    public List<SearchDtos.SearchSuggestionResponse> suggestions(String query, Set<String> requestedTypes, int requestedLimit) {
        String normalizedQuery = normalize(query);
        int limit = Math.max(1, Math.min(requestedLimit, MAX_LIMIT));
        Set<String> types = normalizeTypes(requestedTypes);
        String catalogRoute = currentUserService.requireUser().getRole() == UserRole.AGENT ? "/itineraries" : "/catalog";

        List<SearchDtos.SearchSuggestionResponse> openSearchSuggestions = openSearchClient.search(normalizedQuery, types, limit);
        List<SearchDtos.SearchSuggestionResponse> runtimeSuggestions = buildRuntimeDocuments().stream()
                .filter(document -> types.isEmpty() || types.contains(document.type()))
                .filter(document -> normalizedQuery.isBlank() || normalize(document.searchText()).contains(normalizedQuery))
                .sorted(rank(normalizedQuery))
                .map(document -> document.toSuggestion("postgres"))
                .toList();

        return mergeSuggestions(openSearchSuggestions.stream()
                .map(suggestion -> withRoleRoute(suggestion, catalogRoute))
                .toList(), runtimeSuggestions, limit);
    }

    @Transactional
    public SearchDtos.ReindexResponse reindex() {
        List<SearchDtos.SearchDocument> documents = buildIndexDocuments(true);
        int indexed = openSearchClient.index(documents);
        boolean available = openSearchClient.available();
        String message = available
                ? "OpenSearch index refreshed."
                : "OpenSearch is not available; PostgreSQL suggestions remain active.";
        return new SearchDtos.ReindexResponse(indexed, available, message);
    }

    @Transactional
    public void reindexQuietly() {
        openSearchClient.index(buildIndexDocuments("/catalog", true));
    }

    private List<SearchDtos.SearchDocument> buildRuntimeDocuments() {
        String catalogRoute = currentUserService.requireUser().getRole() == UserRole.AGENT ? "/itineraries" : "/catalog";
        List<SearchDtos.SearchDocument> documents = new ArrayList<>(buildIndexDocuments(catalogRoute, false));
        for (ItineraryDtos.ItinerarySummaryResponse itinerary : itineraryService.list()) {
            documents.add(new SearchDtos.SearchDocument(
                    "ITINERARY",
                    itinerary.id(),
                    itinerary.title(),
                    itinerary.client().fullName() + " · " + itinerary.status(),
                    "/itineraries/" + itinerary.id(),
                    itinerary.quoteCurrency(),
                    null,
                    null,
                    null,
                    join(itinerary.title(), itinerary.client().fullName(), itinerary.client().phone(), itinerary.client().passportNumber(), itinerary.status().name())
            ));
        }
        return documents;
    }

    private List<SearchDtos.SearchDocument> buildIndexDocuments(boolean forceRefresh) {
        String catalogRoute = currentUserService.requireUser().getRole() == UserRole.AGENT ? "/itineraries" : "/catalog";
        return buildIndexDocuments(catalogRoute, forceRefresh);
    }

    private List<SearchDtos.SearchDocument> buildIndexDocuments(String catalogRoute, boolean forceRefresh) {
        List<SearchDtos.SearchDocument> documents = new ArrayList<>(catalogDocuments(catalogRoute, forceRefresh));
        for (ClientDtos.ClientResponse client : clientService.search("")) {
            documents.add(new SearchDtos.SearchDocument(
                    "CLIENT",
                    client.id(),
                    client.fullName(),
                    join(client.phone(), client.passportNumber(), client.email()),
                    "/clients",
                    "Client",
                    null,
                    null,
                    null,
                    join(client.fullName(), client.phone(), client.passportNumber(), client.email(), "client")
            ));
        }
        return documents;
    }

    /**
     * Loads hotels/tours/transports/countries/cities, the N+1-heavy part of the index, and
     * memoizes the result briefly since this otherwise reloads the whole catalog on every
     * search keystroke. Client/itinerary data is never cached here — only catalog data, which
     * doesn't vary per user.
     */
    private List<SearchDtos.SearchDocument> catalogDocuments(String catalogRoute, boolean forceRefresh) {
        CachedCatalogDocuments cached = catalogDocumentsCache.get(catalogRoute);
        Instant now = Instant.now();
        if (!forceRefresh && cached != null && Duration.between(cached.fetchedAt(), now).compareTo(CATALOG_CACHE_TTL) < 0) {
            return cached.documents();
        }
        List<SearchDtos.SearchDocument> documents = buildCatalogDocuments(catalogRoute);
        catalogDocumentsCache.put(catalogRoute, new CachedCatalogDocuments(documents, now));
        return documents;
    }

    private List<SearchDtos.SearchDocument> buildCatalogDocuments(String catalogRoute) {
        List<SearchDtos.SearchDocument> documents = new ArrayList<>();

        for (CatalogDtos.CountryResponse country : catalogService.countries()) {
            documents.add(new SearchDtos.SearchDocument(
                    "COUNTRY",
                    country.id(),
                    country.name(),
                    country.isoCode(),
                    catalogRoute,
                    "Country",
                    null,
                    null,
                    null,
                    join(country.name(), country.isoCode(), "country")
            ));
        }
        for (CatalogDtos.CityResponse city : catalogService.cities(null)) {
            documents.add(new SearchDtos.SearchDocument(
                    "CITY",
                    city.id(),
                    city.name(),
                    city.countryName(),
                    catalogRoute,
                    "City",
                    city.name(),
                    null,
                    null,
                    join(city.name(), city.countryName(), "city")
            ));
        }
        for (CatalogDtos.HotelResponse hotel : catalogService.hotels(null, null)) {
            BigDecimal price = hotel.rooms().stream()
                    .flatMap(room -> room.prices().stream())
                    .findFirst()
                    .map(CatalogDtos.RoomPriceResponse::pricePerNight)
                    .orElse(null);
            documents.add(new SearchDtos.SearchDocument(
                    "HOTEL",
                    hotel.id(),
                    hotel.name(),
                    hotel.cityName() + " · " + hotel.starRating() + " star · " + safe(hotel.location()),
                    catalogRoute,
                    "Hotel",
                    hotel.cityName(),
                    price,
                    hotel.starRating(),
                    join(hotel.name(), hotel.cityName(), hotel.location(), hotel.address(), hotel.childPolicy(), hotel.extraBedPolicy(), hotel.cancellationPolicy(), "hotel", hotel.starRating() + " star")
            ));
        }
        for (CatalogDtos.TourResponse tour : catalogService.tours(null)) {
            documents.add(new SearchDtos.SearchDocument(
                    "TOUR",
                    tour.id(),
                    tour.name(),
                    tour.cityName() + " · adult THB " + tour.adultPrice(),
                    catalogRoute,
                    "Tour",
                    tour.cityName(),
                    tour.adultPrice(),
                    null,
                    join(tour.name(), tour.cityName(), tour.description(), tour.cancellationPolicy(), "tour")
            ));
        }
        for (CatalogDtos.TransportResponse transport : catalogService.transports(null)) {
            documents.add(new SearchDtos.SearchDocument(
                    "TRANSPORT",
                    transport.id(),
                    transport.routeName(),
                    transport.cityName() + " · " + transport.vehicleType() + " · THB " + transport.price(),
                    catalogRoute,
                    "Transport",
                    transport.cityName(),
                    transport.price(),
                    null,
                    join(transport.routeName(), transport.cityName(), transport.fromLocation(), transport.toLocation(), transport.vehicleType(), transport.durationOption(), transport.cancellationPolicy(), "transport")
            ));
        }
        return documents;
    }

    private Comparator<SearchDtos.SearchDocument> rank(String query) {
        return Comparator
                .comparing((SearchDtos.SearchDocument document) -> !normalize(document.title()).startsWith(query))
                .thenComparing(SearchDtos.SearchDocument::type)
                .thenComparing(SearchDtos.SearchDocument::title);
    }

    private Set<String> normalizeTypes(Set<String> types) {
        if (types == null) {
            return Set.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String type : types) {
            if (type != null && !type.isBlank()) {
                normalized.add(type.trim().toUpperCase(Locale.ROOT));
            }
        }
        return normalized;
    }

    private SearchDtos.SearchSuggestionResponse withRoleRoute(SearchDtos.SearchSuggestionResponse suggestion, String catalogRoute) {
        if (Set.of("COUNTRY", "CITY", "HOTEL", "TOUR", "TRANSPORT").contains(suggestion.type())) {
            return new SearchDtos.SearchSuggestionResponse(
                    suggestion.type(),
                    suggestion.id(),
                    suggestion.title(),
                    suggestion.subtitle(),
                    catalogRoute,
                    suggestion.badge(),
                    suggestion.cityName(),
                    suggestion.price(),
                    suggestion.starRating(),
                    suggestion.source()
            );
        }
        return suggestion;
    }

    private List<SearchDtos.SearchSuggestionResponse> mergeSuggestions(
            List<SearchDtos.SearchSuggestionResponse> primary,
            List<SearchDtos.SearchSuggestionResponse> fallback,
            int limit
    ) {
        List<SearchDtos.SearchSuggestionResponse> merged = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        appendUnique(merged, seen, primary, limit);
        appendUnique(merged, seen, fallback, limit);
        return merged;
    }

    private void appendUnique(
            List<SearchDtos.SearchSuggestionResponse> merged,
            Set<String> seen,
            List<SearchDtos.SearchSuggestionResponse> suggestions,
            int limit
    ) {
        for (SearchDtos.SearchSuggestionResponse suggestion : suggestions) {
            if (merged.size() >= limit) {
                return;
            }
            String key = suggestion.type() + "-" + suggestion.id();
            if (seen.add(key)) {
                merged.add(suggestion);
            }
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String join(Object... values) {
        List<String> parts = new ArrayList<>();
        for (Object value : values) {
            if (value != null && !value.toString().isBlank()) {
                parts.add(value.toString());
            }
        }
        return String.join(" ", parts);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "General area" : value;
    }
}
