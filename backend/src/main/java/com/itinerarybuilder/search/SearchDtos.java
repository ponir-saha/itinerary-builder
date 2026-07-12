package com.itinerarybuilder.search;

import java.math.BigDecimal;

public final class SearchDtos {
    private SearchDtos() {
    }

    public record SearchDocument(
            String type,
            Long id,
            String title,
            String subtitle,
            String route,
            String badge,
            String cityName,
            BigDecimal price,
            Integer starRating,
            String searchText
    ) {
        SearchSuggestionResponse toSuggestion(String source) {
            return new SearchSuggestionResponse(type, id, title, subtitle, route, badge, cityName, price, starRating, source);
        }
    }

    public record SearchSuggestionResponse(
            String type,
            Long id,
            String title,
            String subtitle,
            String route,
            String badge,
            String cityName,
            BigDecimal price,
            Integer starRating,
            String source
    ) {
    }

    public record ReindexResponse(int indexed, boolean openSearchAvailable, String message) {
    }
}
