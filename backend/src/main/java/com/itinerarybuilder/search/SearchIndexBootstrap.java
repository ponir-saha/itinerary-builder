package com.itinerarybuilder.search;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class SearchIndexBootstrap {
    private final SearchService searchService;

    public SearchIndexBootstrap(SearchService searchService) {
        this.searchService = searchService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void indexSuggestions() {
        searchService.reindexQuietly();
    }
}
