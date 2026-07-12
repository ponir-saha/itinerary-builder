package com.itinerarybuilder.search;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
public class SearchController {
    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/suggestions")
    public List<SearchDtos.SearchSuggestionResponse> suggestions(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) String types,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return searchService.suggestions(q, parseTypes(types), limit);
    }

    @PostMapping("/reindex")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public SearchDtos.ReindexResponse reindex() {
        return searchService.reindex();
    }

    private Set<String> parseTypes(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(type -> !type.isBlank())
                .collect(Collectors.toSet());
    }
}
