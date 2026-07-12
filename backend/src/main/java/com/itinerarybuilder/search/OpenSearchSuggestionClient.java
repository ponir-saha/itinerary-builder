package com.itinerarybuilder.search;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OpenSearchSuggestionClient {
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;
    private final String indexName;
    private final boolean enabled;

    public OpenSearchSuggestionClient(
            ObjectMapper objectMapper,
            @Value("${app.search.opensearch-url}") String baseUrl,
            @Value("${app.search.index-name}") String indexName,
            @Value("${app.search.enabled}") boolean enabled
    ) {
        this.objectMapper = objectMapper;
        this.baseUrl = stripTrailingSlash(baseUrl);
        this.indexName = indexName;
        this.enabled = enabled;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    public boolean available() {
        if (!enabled) {
            return false;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            int status = httpClient.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            return status >= 200 && status < 500;
        } catch (IOException | InterruptedException | IllegalArgumentException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return false;
        }
    }

    public int index(List<SearchDtos.SearchDocument> documents) {
        if (!available() || documents.isEmpty()) {
            return 0;
        }
        ensureIndex();
        StringBuilder payload = new StringBuilder();
        for (SearchDtos.SearchDocument document : documents) {
            try {
                payload.append(objectMapper.writeValueAsString(new BulkAction(new BulkIndex(document.type() + "-" + document.id()))))
                        .append('\n')
                        .append(objectMapper.writeValueAsString(document))
                        .append('\n');
            } catch (IOException ex) {
                // Skip malformed documents but keep indexing the rest.
            }
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/" + indexName + "/_bulk"))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/x-ndjson")
                    .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 300 ? documents.size() : 0;
        } catch (IOException | InterruptedException | IllegalArgumentException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return 0;
        }
    }

    public List<SearchDtos.SearchSuggestionResponse> search(String query, Set<String> types, int limit) {
        if (!available() || query.isBlank()) {
            return List.of();
        }
        try {
            String payload = objectMapper.writeValueAsString(new SearchRequest(limit, query, types == null || types.isEmpty() ? null : types));
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/" + indexName + "/_search"))
                    .timeout(Duration.ofSeconds(4))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return List.of();
            }
            return parseSearchResponse(response.body(), limit);
        } catch (IOException | InterruptedException | IllegalArgumentException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return List.of();
        }
    }

    private void ensureIndex() {
        try {
            String mappings = """
                    {
                      "mappings": {
                        "properties": {
                          "type": { "type": "keyword" },
                          "title": { "type": "text" },
                          "subtitle": { "type": "text" },
                          "cityName": { "type": "keyword" },
                          "badge": { "type": "text" },
                          "searchText": { "type": "search_as_you_type" }
                        }
                      }
                    }
                    """;
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/" + indexName))
                    .timeout(Duration.ofSeconds(4))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(mappings))
                    .build();
            httpClient.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (IOException | InterruptedException | IllegalArgumentException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private List<SearchDtos.SearchSuggestionResponse> parseSearchResponse(String body, int limit) throws IOException {
        JsonNode hits = objectMapper.readTree(body).path("hits").path("hits");
        List<SearchDtos.SearchSuggestionResponse> suggestions = new ArrayList<>();
        for (JsonNode hit : hits) {
            JsonNode source = hit.path("_source");
            if (source.isMissingNode()) {
                continue;
            }
            SearchDtos.SearchDocument document = objectMapper.treeToValue(source, SearchDtos.SearchDocument.class);
            suggestions.add(document.toSuggestion("opensearch"));
            if (suggestions.size() >= limit) {
                break;
            }
        }
        return suggestions;
    }

    private static String stripTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "http://localhost:9200";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private record BulkAction(BulkIndex index) {
    }

    private record BulkIndex(String _id) {
    }

    private record SearchRequest(int size, SearchQuery query) {
        SearchRequest(int size, String query, Set<String> types) {
            this(size, SearchQuery.of(query, types));
        }
    }

    private record SearchQuery(BoolQuery bool) {
        static SearchQuery of(String query, Set<String> types) {
            List<Object> filters = types == null || types.isEmpty()
                    ? List.of()
                    : List.of(new TermsFilter(new TermsTypes(types)));
            return new SearchQuery(new BoolQuery(
                    List.of(new MatchBoolPrefix(new SearchText(query))),
                    filters
            ));
        }
    }

    private record BoolQuery(List<Object> must, List<Object> filter) {
    }

    private record MatchBoolPrefix(SearchText match_bool_prefix) {
    }

    private record SearchText(String searchText) {
    }

    private record TermsFilter(TermsTypes terms) {
    }

    private record TermsTypes(Set<String> type) {
    }
}
