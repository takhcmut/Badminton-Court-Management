package com.badmintonclub.modules.location.application;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.badmintonclub.common.response.location.AdministrativeDivisionProvinceResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AdministrativeDivisionService {

    private static final Logger log = LoggerFactory.getLogger(AdministrativeDivisionService.class);
    private static final TypeReference<List<AdministrativeDivisionProvinceResponse>> PROVINCE_LIST_TYPE =
        new TypeReference<>() {};

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${app.administrative-divisions.base-url:https://provinces.open-api.vn/api/}")
    private String baseUrl;

    @Value("${app.administrative-divisions.cache-ttl-minutes:720}")
    private long cacheTtlMinutes;

    @Value("${app.administrative-divisions.timeout-ms:5000}")
    private long timeoutMs;

    private volatile CacheEntry cacheEntry;

    public AdministrativeDivisionService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    }

    public List<AdministrativeDivisionProvinceResponse> getAdministrativeDivisions() {
        CacheEntry cached = cacheEntry;
        Instant now = Instant.now();
        if (cached != null && now.isBefore(cached.expiresAt())) {
            return cached.items();
        }

        synchronized (this) {
            cached = cacheEntry;
            now = Instant.now();
            if (cached != null && now.isBefore(cached.expiresAt())) {
                return cached.items();
            }

            List<AdministrativeDivisionProvinceResponse> items = fetchAdministrativeDivisions();
            cacheEntry = new CacheEntry(items, now.plus(Duration.ofMinutes(Math.max(1, cacheTtlMinutes))));
            return items;
        }
    }

    private List<AdministrativeDivisionProvinceResponse> fetchAdministrativeDivisions() {
        RuntimeException lastError = null;

        for (URI uri : buildCandidateUris()) {
            HttpRequest request = HttpRequest.newBuilder(uri)
                .GET()
                .timeout(Duration.ofMillis(Math.max(1000, timeoutMs)))
                .header("Accept", "application/json")
                .build();

            try {
                HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
                );

                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new IllegalStateException(
                        "Administrative division API returned status " + response.statusCode()
                    );
                }

                List<AdministrativeDivisionProvinceResponse> payload =
                    objectMapper.readValue(response.body(), PROVINCE_LIST_TYPE);

                return payload == null
                    ? List.of()
                    : payload.stream()
                        .map(AdministrativeDivisionProvinceResponse::normalize)
                        .filter(province -> !province.code().isBlank() && !province.name().isBlank())
                        .toList();
            } catch (IOException | InterruptedException ex) {
                if (ex instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                log.warn("Unable to fetch administrative divisions from {}", uri, ex);
                lastError = new IllegalStateException("Unable to load administrative divisions", ex);
            } catch (RuntimeException ex) {
                log.warn("Administrative division endpoint {} failed", uri, ex);
                lastError = ex;
            }
        }

        throw lastError == null
            ? new IllegalStateException("Unable to load administrative divisions")
            : lastError;
    }

    private List<URI> buildCandidateUris() {
        String normalizedBaseUrl = baseUrl == null ? "" : baseUrl.trim();
        if (normalizedBaseUrl.isEmpty()) {
            normalizedBaseUrl = "https://provinces.open-api.vn/api/";
        }
        if (!normalizedBaseUrl.endsWith("/") && !normalizedBaseUrl.contains("?")) {
            normalizedBaseUrl = normalizedBaseUrl + "/";
        }

        Set<String> candidates = new LinkedHashSet<>();
        candidates.add(appendDepthParameter(normalizedBaseUrl));

        if (normalizedBaseUrl.contains("/api/v2/")) {
            candidates.add(appendDepthParameter(normalizedBaseUrl.replace("/api/v2/", "/api/")));
        } else if (normalizedBaseUrl.contains("/api/")) {
            candidates.add(appendDepthParameter(normalizedBaseUrl.replace("/api/", "/api/v2/")));
        }

        List<URI> uris = new ArrayList<>();
        for (String candidate : candidates) {
            uris.add(URI.create(candidate));
        }
        return uris;
    }

    private String appendDepthParameter(String value) {
        if (value.contains("depth=")) {
            return value;
        }
        return value + (value.contains("?") ? "&depth=3" : "?depth=3");
    }

    private record CacheEntry(
        List<AdministrativeDivisionProvinceResponse> items,
        Instant expiresAt
    ) {}
}
