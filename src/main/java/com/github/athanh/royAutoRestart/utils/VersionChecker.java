package com.github.athanh.royAutoRestart.utils;

import org.bukkit.plugin.Plugin;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Asynchronously checks for plugin updates against the SpigotMC public API
 * with 30-minute result caching and semantic version comparison.
 */
public class VersionChecker {

    public static final int RESOURCE_ID = 124361;
    public static final String API_URL = "https://api.spigotmc.org/legacy/update.php?resource=" + RESOURCE_ID;
    public static final String RESOURCE_URL = "https://www.spigotmc.org/resources/royautorestart." + RESOURCE_ID + "/";

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);
    private static final long CACHE_TTL_MILLIS = TimeUnit.MINUTES.toMillis(30);

    public enum Status {
        UP_TO_DATE,
        OUTDATED,
        AHEAD,
        ERROR
    }

    public record VersionResult(Status status, String currentVersion, String latestVersion, String errorMessage) {
    }

    private record CachedEntry(VersionResult result, long timestampMillis) {
        boolean isExpired(long nowMillis) {
            return (nowMillis - timestampMillis) >= CACHE_TTL_MILLIS;
        }
    }

    private final Plugin plugin;
    private final HttpClient httpClient;
    private final AtomicReference<CachedEntry> cache = new AtomicReference<>();
    private volatile boolean enabled = true;

    public VersionChecker(Plugin plugin) {
        this.plugin = plugin;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Checks for updates asynchronously, returning a cached result if within the 30-minute TTL.
     */
    public CompletableFuture<VersionResult> checkAsync() {
        CachedEntry cached = cache.get();
        long now = System.currentTimeMillis();
        if (cached != null && !cached.isExpired(now)) {
            return CompletableFuture.completedFuture(cached.result());
        }

        String currentVersion = plugin.getDescription().getVersion();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", "RoyAutoRestart/" + currentVersion)
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        return new VersionResult(Status.ERROR, currentVersion, "",
                                "HTTP " + response.statusCode());
                    }
                    String body = response.body() == null ? "" : response.body().trim();
                    if (body.isEmpty()) {
                        return new VersionResult(Status.ERROR, currentVersion, "", "Empty response");
                    }
                    Status status = compareVersions(currentVersion, body);
                    VersionResult result = new VersionResult(status, currentVersion, body, null);
                    cache.set(new CachedEntry(result, System.currentTimeMillis()));
                    return result;
                })
                .exceptionally(ex -> new VersionResult(Status.ERROR, currentVersion, "",
                        ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage()));
    }

    /**
     * Clears the cached update check result (e.g. on plugin reload).
     */
    public void clearCache() {
        cache.set(null);
    }

    /**
     * Compares two semantic version strings (supporting 'v' prefix, '-SNAPSHOT'/pre-release tags,
     * and variable-length dot-separated numeric parts).
     *
     * @return {@link Status#UP_TO_DATE}, {@link Status#OUTDATED}, or {@link Status#AHEAD}
     */
    public static Status compareVersions(String currentRaw, String latestRaw) {
        if (currentRaw == null || latestRaw == null) {
            return Status.ERROR;
        }

        ParsedVersion current = parseVersion(currentRaw);
        ParsedVersion latest = parseVersion(latestRaw);

        int maxLen = Math.max(current.parts.length, latest.parts.length);
        for (int i = 0; i < maxLen; i++) {
            int curPart = i < current.parts.length ? current.parts[i] : 0;
            int latPart = i < latest.parts.length ? latest.parts[i] : 0;
            if (curPart < latPart) {
                return Status.OUTDATED;
            }
            if (curPart > latPart) {
                return Status.AHEAD;
            }
        }

        if (current.preRelease && !latest.preRelease) {
            return Status.OUTDATED;
        }
        if (!current.preRelease && latest.preRelease) {
            return Status.AHEAD;
        }
        return Status.UP_TO_DATE;
    }

    private record ParsedVersion(int[] parts, boolean preRelease) {
    }

    private static ParsedVersion parseVersion(String raw) {
        String normalized = raw.trim();
        if (normalized.toLowerCase(Locale.ROOT).startsWith("v")) {
            normalized = normalized.substring(1).trim();
        }

        boolean preRelease = false;
        int plusIdx = normalized.indexOf('+');
        if (plusIdx >= 0) {
            normalized = normalized.substring(0, plusIdx);
        }
        int dashIdx = normalized.indexOf('-');
        if (dashIdx >= 0) {
            preRelease = true;
            normalized = normalized.substring(0, dashIdx);
        }

        String[] segments = normalized.split("\\.");
        int[] parts = new int[segments.length];
        for (int i = 0; i < segments.length; i++) {
            parts[i] = parseLeadingInt(segments[i]);
        }
        return new ParsedVersion(parts, preRelease);
    }

    private static int parseLeadingInt(String segment) {
        if (segment == null || segment.isEmpty()) {
            return 0;
        }
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            if (Character.isDigit(c)) {
                digits.append(c);
            } else {
                break;
            }
        }
        if (digits.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(digits.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
