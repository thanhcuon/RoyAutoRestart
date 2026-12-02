package com.github.athanh.royAutoRestart.manager;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Handles asynchronous Discord Webhook notifications supporting the full Discord
 * Execute Webhook JSON payload, per-event configuration, rate-limit handling,
 * bounded retries, and synchronous flush before server shutdown.
 */
public class DiscordManager {

    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(5);
    private static final int MAX_RETRIES = 3;
    private static final int FLAG_SUPPRESS_EMBEDS = 1 << 2;        // 4
    private static final int FLAG_SUPPRESS_NOTIFICATIONS = 1 << 12; // 4096
    private static final DateTimeFormatter DISPLAY_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    public enum EventType {
        COUNTDOWN("countdown"),
        RESTARTING_NOW("restarting-now"),
        COMPLETED("completed"),
        CANCELLED("cancelled"),
        FAILED("failed");

        private final String key;

        EventType(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }
    }

    private final Plugin plugin;
    private final ExecutorService executor;
    private final HttpClient httpClient;

    private ZoneId zoneId;
    private volatile boolean enabled;
    private volatile String webhookUrl;
    private volatile URI webhookUri;

    private String username;
    private String avatarUrl;
    private boolean tts;
    private String threadName;
    private boolean suppressEmbeds;
    private boolean suppressNotifications;

    private List<String> allowedMentionsParse = Collections.emptyList();
    private List<String> allowedMentionsRoles = Collections.emptyList();
    private List<String> allowedMentionsUsers = Collections.emptyList();

    private List<Integer> notifyIntervals = Collections.emptyList();

    // Global embed defaults
    private String defaultAuthorName;
    private String defaultAuthorUrl;
    private String defaultAuthorIconUrl;
    private String defaultFooterText;
    private String defaultFooterIconUrl;

    private final Map<EventType, EventConfig> events = new EnumMap<>(EventType.class);
    private volatile long rateLimitResetAtMillis = 0L;

    public DiscordManager(Plugin plugin, FileConfiguration discordConfig, ZoneId zoneId) {
        this.plugin = plugin;
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "RoyAutoRestart-Discord");
            t.setDaemon(true);
            return t;
        });
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(HTTP_TIMEOUT)
                .build();
        loadConfig(discordConfig, zoneId);
    }

    public void loadConfig(FileConfiguration config, ZoneId zoneId) {
        this.zoneId = zoneId != null ? zoneId : ZoneId.of("Asia/Ho_Chi_Minh");
        this.events.clear();

        if (config == null) {
            this.enabled = false;
            this.webhookUrl = "";
            this.webhookUri = null;
            return;
        }

        this.enabled = config.getBoolean("enabled", false);
        this.webhookUrl = config.getString("webhook-url", "").trim();
        this.webhookUri = validateWebhookUri(this.webhookUrl);

        if (this.enabled && this.webhookUri == null) {
            plugin.getLogger().warning("[RoyAutoRestart] Discord webhook is enabled, but 'webhook-url' is missing or invalid (must start with https://).");
        }

        this.username = config.getString("username", "RoyAutoRestart");
        this.avatarUrl = config.getString("avatar-url", "");
        this.tts = config.getBoolean("tts", false);
        this.threadName = config.getString("thread-name", "");
        this.suppressEmbeds = config.getBoolean("flags.suppress-embeds", false);
        this.suppressNotifications = config.getBoolean("flags.suppress-notifications", false);

        this.allowedMentionsParse = config.getStringList("allowed-mentions.parse");
        this.allowedMentionsRoles = config.getStringList("allowed-mentions.roles");
        this.allowedMentionsUsers = config.getStringList("allowed-mentions.users");

        this.notifyIntervals = config.getIntegerList("notify-intervals");

        this.defaultAuthorName = config.getString("embed-defaults.author.name", "RoyAutoRestart");
        this.defaultAuthorUrl = config.getString("embed-defaults.author.url", "");
        this.defaultAuthorIconUrl = config.getString("embed-defaults.author.icon-url", "");
        this.defaultFooterText = config.getString("embed-defaults.footer.text", "RoyAutoRestart v%version% • %time_now% (%timezone%)");
        this.defaultFooterIconUrl = config.getString("embed-defaults.footer.icon-url", "");

        for (EventType type : EventType.values()) {
            ConfigurationSection section = config.getConfigurationSection("events." + type.getKey());
            if (section == null) {
                section = config.getConfigurationSection(type.getKey());
            }
            events.put(type, EventConfig.fromSection(section));
        }
    }

    private URI validateWebhookUri(String rawUrl) {
        if (rawUrl == null || rawUrl.isEmpty() || rawUrl.contains("YOUR_DISCORD_WEBHOOK_URL")) {
            return null;
        }
        if (!rawUrl.toLowerCase(Locale.ROOT).startsWith("https://")) {
            return null;
        }
        try {
            URI uri = URI.create(rawUrl);
            if (uri.getHost() == null || uri.getHost().isEmpty()) {
                return null;
            }
            return uri;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isEnabled() {
        return enabled && webhookUri != null;
    }

    public boolean shouldNotify(int seconds) {
        if (!isEnabled()) {
            return false;
        }
        EventConfig cfg = events.get(EventType.COUNTDOWN);
        return cfg != null && cfg.enabled && notifyIntervals != null && notifyIntervals.contains(seconds);
    }

    public void sendCountdown(int seconds) {
        if (!shouldNotify(seconds)) {
            return;
        }
        sendEventAsync(EventType.COUNTDOWN, seconds);
    }

    public void sendRestartingNow() {
        if (!isEnabled()) {
            return;
        }
        sendEventAsync(EventType.RESTARTING_NOW, 0);
    }

    /**
     * Sends the "restarting-now" webhook and blocks up to {@code timeoutMs}
     * so the final notification completes before server shutdown.
     */
    public void sendRestartingNowAndWait(long timeoutMs) {
        if (!isEnabled()) {
            return;
        }
        CompletableFuture<Void> future = sendEventAsync(EventType.RESTARTING_NOW, 0);
        if (future == null) {
            return;
        }
        try {
            future.get(Math.max(100L, timeoutMs), TimeUnit.MILLISECONDS);
        } catch (Exception ignored) {
            // Do not block shutdown past timeoutMs
        }
    }

    public void sendCompleted() {
        if (!isEnabled()) {
            return;
        }
        sendEventAsync(EventType.COMPLETED, 0);
    }

    public void sendCancelled() {
        if (!isEnabled()) {
            return;
        }
        sendEventAsync(EventType.CANCELLED, 0);
    }

    public void sendFailed() {
        if (!isEnabled()) {
            return;
        }
        sendEventAsync(EventType.FAILED, 0);
    }

    private CompletableFuture<Void> sendEventAsync(EventType type, int seconds) {
        EventConfig eventConfig = events.get(type);
        if (eventConfig == null || !eventConfig.enabled || webhookUri == null) {
            return null;
        }

        ZonedDateTime now = ZonedDateTime.now(zoneId);
        String timeNow = now.format(DISPLAY_TIME_FORMAT);
        String isoTimestamp = now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        String timezone = zoneId.getId();
        String version = plugin.getDescription().getVersion();
        String timeStr = String.valueOf(seconds);

        String payload = buildPayload(eventConfig, timeStr, timeNow, timezone, version, isoTimestamp);
        if (payload == null) {
            return null;
        }

        URI targetUri = this.webhookUri;
        return CompletableFuture.runAsync(() -> executeWithRetries(targetUri, payload), executor);
    }

    private void executeWithRetries(URI uri, String payload) {
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                long waitBefore = rateLimitResetAtMillis - System.currentTimeMillis();
                if (waitBefore > 0) {
                    Thread.sleep(Math.min(waitBefore, 5000L));
                }

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(uri)
                        .timeout(HTTP_TIMEOUT)
                        .header("Content-Type", "application/json; charset=UTF-8")
                        .header("User-Agent", "RoyAutoRestart/" + plugin.getDescription().getVersion())
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                int code = response.statusCode();

                handleRateLimitHeaders(response);

                if (code >= 200 && code < 300) {
                    return;
                }

                if (code == 429) {
                    long retryAfterMs = parseRetryAfterMillis(response);
                    if (attempt < MAX_RETRIES) {
                        Thread.sleep(Math.min(Math.max(retryAfterMs, 500L), 5000L));
                        continue;
                    }
                    plugin.getLogger().warning("[RoyAutoRestart] Discord Webhook rate-limited (HTTP 429) after " + MAX_RETRIES + " attempts.");
                    return;
                }

                if (code >= 500 && attempt < MAX_RETRIES) {
                    Thread.sleep(500L * attempt);
                    continue;
                }

                plugin.getLogger().warning("[RoyAutoRestart] Discord Webhook returned HTTP " + code);
                return;
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                if (attempt == MAX_RETRIES) {
                    plugin.getLogger().warning("[RoyAutoRestart] Failed to send Discord Webhook (" + e.getClass().getSimpleName() + ").");
                }
            }
        }
    }

    private void handleRateLimitHeaders(HttpResponse<String> response) {
        response.headers().firstValue("X-RateLimit-Remaining").ifPresent(rem -> {
            if ("0".equals(rem.trim())) {
                long resetAfterMs = response.headers().firstValue("X-RateLimit-Reset-After")
                        .map(this::parseSecondsToMillis)
                        .orElse(1000L);
                rateLimitResetAtMillis = System.currentTimeMillis() + Math.min(resetAfterMs, 5000L);
            }
        });
    }

    private long parseRetryAfterMillis(HttpResponse<String> response) {
        return response.headers().firstValue("Retry-After")
                .map(this::parseSecondsToMillis)
                .orElse(1000L);
    }

    private long parseSecondsToMillis(String value) {
        try {
            double seconds = Double.parseDouble(value.trim());
            return (long) (seconds * 1000.0);
        } catch (NumberFormatException e) {
            return 1000L;
        }
    }

    private String buildPayload(EventConfig event, String time, String timeNow, String timezone, String version, String isoTimestamp) {
        String content = replacePlaceholders(event.content, time, timeNow, timezone, version);
        boolean hasContent = content != null && !content.isEmpty();
        boolean hasEmbed = event.embedEnabled;

        if (!hasContent && !hasEmbed) {
            return null;
        }

        JsonBuilder root = new JsonBuilder();
        if (hasContent) {
            root.field("content", content);
        }
        String resolvedUser = replacePlaceholders(username, time, timeNow, timezone, version);
        if (notEmpty(resolvedUser)) {
            root.field("username", resolvedUser);
        }
        if (notEmpty(avatarUrl)) {
            root.field("avatar_url", avatarUrl);
        }
        if (tts) {
            root.field("tts", true);
        }
        String resolvedThread = replacePlaceholders(threadName, time, timeNow, timezone, version);
        if (notEmpty(resolvedThread)) {
            root.field("thread_name", resolvedThread);
        }

        int flags = 0;
        if (suppressEmbeds) {
            flags |= FLAG_SUPPRESS_EMBEDS;
        }
        if (suppressNotifications) {
            flags |= FLAG_SUPPRESS_NOTIFICATIONS;
        }
        if (flags != 0) {
            root.field("flags", flags);
        }

        JsonBuilder allowedMentions = buildAllowedMentions();
        if (allowedMentions != null) {
            root.rawField("allowed_mentions", allowedMentions.build());
        }

        if (hasEmbed) {
            JsonBuilder embed = buildEmbed(event, time, timeNow, timezone, version, isoTimestamp);
            root.rawField("embeds", "[" + embed.build() + "]");
        }

        return root.build();
    }

    private JsonBuilder buildAllowedMentions() {
        boolean hasParse = allowedMentionsParse != null && !allowedMentionsParse.isEmpty();
        boolean hasRoles = allowedMentionsRoles != null && !allowedMentionsRoles.isEmpty();
        boolean hasUsers = allowedMentionsUsers != null && !allowedMentionsUsers.isEmpty();
        if (!hasParse && !hasRoles && !hasUsers) {
            return null;
        }
        JsonBuilder obj = new JsonBuilder();
        if (hasParse) {
            obj.stringArray("parse", allowedMentionsParse);
        }
        if (hasRoles) {
            obj.stringArray("roles", allowedMentionsRoles);
        }
        if (hasUsers) {
            obj.stringArray("users", allowedMentionsUsers);
        }
        return obj;
    }

    private JsonBuilder buildEmbed(EventConfig event, String time, String timeNow, String timezone, String version, String isoTimestamp) {
        JsonBuilder embed = new JsonBuilder();

        String title = replacePlaceholders(event.title, time, timeNow, timezone, version);
        if (notEmpty(title)) {
            embed.field("title", title);
        }
        if (notEmpty(event.url)) {
            embed.field("url", event.url);
        }
        String desc = replacePlaceholders(event.description, time, timeNow, timezone, version);
        if (notEmpty(desc)) {
            embed.field("description", desc);
        }
        embed.field("color", event.color);

        if (event.timestamp) {
            embed.field("timestamp", isoTimestamp);
        }

        String authorName = replacePlaceholders(
                notEmpty(event.authorName) ? event.authorName : defaultAuthorName,
                time, timeNow, timezone, version);
        String authorUrl = notEmpty(event.authorUrl) ? event.authorUrl : defaultAuthorUrl;
        String authorIcon = notEmpty(event.authorIconUrl) ? event.authorIconUrl : defaultAuthorIconUrl;
        if (notEmpty(authorName)) {
            JsonBuilder author = new JsonBuilder().field("name", authorName);
            if (notEmpty(authorUrl)) {
                author.field("url", authorUrl);
            }
            if (notEmpty(authorIcon)) {
                author.field("icon_url", authorIcon);
            }
            embed.rawField("author", author.build());
        }

        String footerText = replacePlaceholders(
                notEmpty(event.footerText) ? event.footerText : defaultFooterText,
                time, timeNow, timezone, version);
        String footerIcon = notEmpty(event.footerIconUrl) ? event.footerIconUrl : defaultFooterIconUrl;
        if (notEmpty(footerText)) {
            JsonBuilder footer = new JsonBuilder().field("text", footerText);
            if (notEmpty(footerIcon)) {
                footer.field("icon_url", footerIcon);
            }
            embed.rawField("footer", footer.build());
        }

        if (notEmpty(event.thumbnailUrl)) {
            embed.rawField("thumbnail", new JsonBuilder().field("url", event.thumbnailUrl).build());
        }
        if (notEmpty(event.imageUrl)) {
            embed.rawField("image", new JsonBuilder().field("url", event.imageUrl).build());
        }

        if (!event.fields.isEmpty()) {
            StringBuilder fieldsArray = new StringBuilder("[");
            boolean first = true;
            for (EmbedField field : event.fields) {
                String name = replacePlaceholders(field.name, time, timeNow, timezone, version);
                String val = replacePlaceholders(field.value, time, timeNow, timezone, version);
                if (!notEmpty(name) && !notEmpty(val)) {
                    continue;
                }
                if (!first) {
                    fieldsArray.append(",");
                }
                first = false;
                fieldsArray.append(new JsonBuilder()
                        .field("name", notEmpty(name) ? name : "\u200B")
                        .field("value", notEmpty(val) ? val : "\u200B")
                        .field("inline", field.inline)
                        .build());
            }
            fieldsArray.append("]");
            if (!first) {
                embed.rawField("fields", fieldsArray.toString());
            }
        }

        return embed;
    }

    private static String replacePlaceholders(String text, String time, String timeNow, String timezone, String version) {
        if (text == null) {
            return null;
        }
        return text.replace("%time%", time)
                .replace("%time_now%", timeNow)
                .replace("%timezone%", timezone)
                .replace("%version%", version);
    }

    private static boolean notEmpty(String s) {
        return s != null && !s.isEmpty();
    }

    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private record EmbedField(String name, String value, boolean inline) {
    }

    private static final class EventConfig {
        final boolean enabled;
        final String content;
        final boolean embedEnabled;
        final String title;
        final String url;
        final String description;
        final int color;
        final boolean timestamp;
        final String authorName;
        final String authorUrl;
        final String authorIconUrl;
        final String footerText;
        final String footerIconUrl;
        final String thumbnailUrl;
        final String imageUrl;
        final List<EmbedField> fields;

        private EventConfig(boolean enabled, String content, boolean embedEnabled, String title, String url,
                            String description, int color, boolean timestamp, String authorName, String authorUrl,
                            String authorIconUrl, String footerText, String footerIconUrl, String thumbnailUrl,
                            String imageUrl, List<EmbedField> fields) {
            this.enabled = enabled;
            this.content = content;
            this.embedEnabled = embedEnabled;
            this.title = title;
            this.url = url;
            this.description = description;
            this.color = color;
            this.timestamp = timestamp;
            this.authorName = authorName;
            this.authorUrl = authorUrl;
            this.authorIconUrl = authorIconUrl;
            this.footerText = footerText;
            this.footerIconUrl = footerIconUrl;
            this.thumbnailUrl = thumbnailUrl;
            this.imageUrl = imageUrl;
            this.fields = fields;
        }

        static EventConfig fromSection(ConfigurationSection section) {
            if (section == null) {
                return new EventConfig(false, "", false, "", "", "", 0xFFAA00, false,
                        "", "", "", "", "", "", "", Collections.emptyList());
            }

            boolean enabled = section.getBoolean("enabled", true);
            String content = section.getString("content", "");

            ConfigurationSection embed = section.getConfigurationSection("embed");
            if (embed == null) {
                return new EventConfig(enabled, content, false, "", "", "", 0xFFAA00, false,
                        "", "", "", "", "", "", "", Collections.emptyList());
            }

            boolean embedEnabled = embed.getBoolean("enabled", true);
            String title = embed.getString("title", "");
            String url = embed.getString("url", "");
            String description = embed.getString("description", "");
            int color = parseColor(embed.getString("color", "#FFAA00"));
            boolean timestamp = embed.getBoolean("timestamp", true);

            String authorName = embed.getString("author.name", "");
            String authorUrl = embed.getString("author.url", "");
            String authorIconUrl = embed.getString("author.icon-url", "");

            String footerText = embed.getString("footer.text", "");
            String footerIconUrl = embed.getString("footer.icon-url", "");

            String thumbnailUrl = embed.getString("thumbnail.url", "");
            String imageUrl = embed.getString("image.url", "");

            List<EmbedField> fields = new ArrayList<>();
            List<Map<?, ?>> rawFields = embed.getMapList("fields");
            for (Map<?, ?> map : rawFields) {
                Object nameObj = map.get("name");
                Object valObj = map.get("value");
                Object inlineObj = map.get("inline");
                String name = nameObj != null ? String.valueOf(nameObj) : "";
                String val = valObj != null ? String.valueOf(valObj) : "";
                boolean inline = inlineObj instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(inlineObj));
                fields.add(new EmbedField(name, val, inline));
            }

            return new EventConfig(enabled, content, embedEnabled, title, url, description, color, timestamp,
                    authorName, authorUrl, authorIconUrl, footerText, footerIconUrl, thumbnailUrl, imageUrl, fields);
        }

        private static int parseColor(String raw) {
            if (raw == null || raw.isEmpty()) {
                return 0xFFAA00;
            }
            String cleaned = raw.trim();
            try {
                if (cleaned.startsWith("#")) {
                    return Integer.parseInt(cleaned.substring(1), 16);
                }
                if (cleaned.startsWith("0x") || cleaned.startsWith("0X")) {
                    return Integer.parseInt(cleaned.substring(2), 16);
                }
                return Integer.parseInt(cleaned);
            } catch (NumberFormatException e) {
                return 0xFFAA00;
            }
        }
    }

    private static final class JsonBuilder {
        private final StringBuilder sb = new StringBuilder("{");
        private boolean first = true;

        JsonBuilder field(String key, String value) {
            appendKey(key);
            sb.append('"').append(escape(value)).append('"');
            return this;
        }

        JsonBuilder field(String key, int value) {
            appendKey(key);
            sb.append(value);
            return this;
        }

        JsonBuilder field(String key, boolean value) {
            appendKey(key);
            sb.append(value);
            return this;
        }

        JsonBuilder stringArray(String key, List<String> values) {
            appendKey(key);
            sb.append('[');
            for (int i = 0; i < values.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append('"').append(escape(values.get(i))).append('"');
            }
            sb.append(']');
            return this;
        }

        JsonBuilder rawField(String key, String rawJson) {
            appendKey(key);
            sb.append(rawJson);
            return this;
        }

        String build() {
            return sb.toString() + "}";
        }

        private void appendKey(String key) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append('"').append(escape(key)).append("\":");
        }

        private static String escape(String s) {
            if (s == null) {
                return "";
            }
            StringBuilder out = new StringBuilder(s.length());
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                switch (c) {
                    case '\\' -> out.append("\\\\");
                    case '"' -> out.append("\\\"");
                    case '\b' -> out.append("\\b");
                    case '\f' -> out.append("\\f");
                    case '\n' -> out.append("\\n");
                    case '\r' -> out.append("\\r");
                    case '\t' -> out.append("\\t");
                    default -> {
                        if (c < 0x20) {
                            out.append(String.format("\\u%04x", (int) c));
                        } else {
                            out.append(c);
                        }
                    }
                }
            }
            return out.toString();
        }
    }
}
