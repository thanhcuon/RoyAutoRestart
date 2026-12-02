package com.github.athanh.royAutoRestart.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class for color and rich-text processing using Adventure MiniMessage.
 * Supports:
 * - All standard MiniMessage tags (<gradient:...>, <rainbow>, <red>, <bold>, <click:...>, <hover:...>, <#RRGGBB>, etc.)
 * - Legacy gradient syntax with trailing non-hex tokens like <gradient:#aaaaaa:#bbbbbb:#cccccc:#N>
 * - Hex colors (&#RRGGBB, §#RRGGBB, &x&r&r&g&g&b&b, §x§r§r§g§g§b§b)
 * - Legacy color & formatting codes (&0-&f, &k-&o, &r, §0-§f...)
 * - Mixing MiniMessage, Hex, and Legacy codes in the same line.
 */
public final class ColorUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.builder()
            .character('§')
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final PlainTextComponentSerializer PLAIN_SERIALIZER = PlainTextComponentSerializer.plainText();

    private static final Pattern SPIGOT_HEX_PATTERN = Pattern.compile("(?i)[&§]x((?:[&§][0-9a-f]){6})");
    private static final Pattern AMPERSAND_HEX_PATTERN = Pattern.compile("(?i)[&§]#([0-9a-f]{6})");
    private static final Pattern LEGACY_CODE_PATTERN = Pattern.compile("(?i)[&§]([0-9a-fk-or])");
    private static final Pattern GRADIENT_OPEN_PATTERN = Pattern.compile("(?i)<gradient:([^>]+)>");
    private static final Pattern HEX_TOKEN_PATTERN = Pattern.compile("(?i)^#([0-9a-f]{3}|[0-9a-f]{6})$");

    private static final Map<Character, String> LEGACY_TO_MINIMESSAGE = Map.ofEntries(
            Map.entry('0', "<black>"),
            Map.entry('1', "<dark_blue>"),
            Map.entry('2', "<dark_green>"),
            Map.entry('3', "<dark_aqua>"),
            Map.entry('4', "<dark_red>"),
            Map.entry('5', "<dark_purple>"),
            Map.entry('6', "<gold>"),
            Map.entry('7', "<gray>"),
            Map.entry('8', "<dark_gray>"),
            Map.entry('9', "<blue>"),
            Map.entry('a', "<green>"),
            Map.entry('b', "<aqua>"),
            Map.entry('c', "<red>"),
            Map.entry('d', "<light_purple>"),
            Map.entry('e', "<yellow>"),
            Map.entry('f', "<white>"),
            Map.entry('k', "<obfuscated>"),
            Map.entry('l', "<bold>"),
            Map.entry('m', "<strikethrough>"),
            Map.entry('n', "<underlined>"),
            Map.entry('o', "<italic>"),
            Map.entry('r', "<reset>")
    );

    private ColorUtil() {
        // Utility class
    }

    /**
     * Parse text (supporting MiniMessage, Hex, and Legacy codes) into an Adventure {@link Component}.
     *
     * @param text Input text
     * @return Parsed Component, or {@link Component#empty()} if null or empty
     */
    public static Component toComponent(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        String normalized = normalizeToMiniMessage(text);
        return MINI_MESSAGE.deserialize(normalized);
    }

    /**
     * Colorize a string into legacy §-formatted text (including §x§r§r§g§g§b§b hex codes)
     * for compatibility with Bukkit/Spigot/Paper/Folia 1.18-26.3.
     *
     * @param text Text to colorize
     * @return Formatted legacy string containing § color codes
     */
    public static String colorize(String text) {
        if (text == null || text.isEmpty()) {
            return text == null ? "" : text;
        }
        return LEGACY_SERIALIZER.serialize(toComponent(text));
    }

    /**
     * Colorize a list of strings.
     *
     * @param lines List of strings
     * @return Colorized list of strings
     */
    public static List<String> colorizeList(List<String> lines) {
        if (lines == null) {
            return new ArrayList<>();
        }
        List<String> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            result.add(colorize(line));
        }
        return result;
    }

    /**
     * Strip all color codes, formatting, and MiniMessage tags from text.
     *
     * @param text Input text
     * @return Plain text without formatting
     */
    public static String stripColor(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return PLAIN_SERIALIZER.serialize(toComponent(text));
    }

    /**
     * Pre-normalize legacy &amp;/§ codes, &#RRGGBB, &amp;x&amp;r..., and legacy &lt;gradient:...:#N&gt;
     * into standard MiniMessage tags while leaving existing tag attributes untouched.
     */
    private static String normalizeToMiniMessage(String text) {
        // 1. Normalize legacy <gradient:#a:#b:#c:#N> tags
        String result = normalizeGradientTags(text);

        // 2. Replace legacy codes only outside of <...> tags so URLs/attributes inside tags are never corrupted
        StringBuilder out = new StringBuilder(result.length() + 16);
        int i = 0;
        int len = result.length();
        while (i < len) {
            char c = result.charAt(i);
            if (c == '<') {
                int closeIdx = findTagClose(result, i);
                if (closeIdx != -1) {
                    out.append(result, i, closeIdx + 1);
                    i = closeIdx + 1;
                    continue;
                }
            }
            int nextTag = result.indexOf('<', i);
            String segment = (nextTag == -1) ? result.substring(i) : result.substring(i, nextTag);
            out.append(replaceLegacySegment(segment));
            if (nextTag == -1) {
                break;
            }
            i = nextTag;
        }
        return out.toString();
    }

    private static int findTagClose(String s, int openIdx) {
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        for (int i = openIdx + 1; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
            } else if (ch == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
            } else if (ch == '>' && !inSingleQuote && !inDoubleQuote) {
                return i;
            }
        }
        return -1;
    }

    private static String replaceLegacySegment(String segment) {
        if (segment.isEmpty()) {
            return segment;
        }

        // Convert &x&r&r&g&g&b&b / §x§r§r§g§g§b§b -> <#rrggbb>
        Matcher spigotMatcher = SPIGOT_HEX_PATTERN.matcher(segment);
        StringBuilder sb1 = new StringBuilder();
        while (spigotMatcher.find()) {
            String rawDigits = spigotMatcher.group(1).replaceAll("[&§]", "").toLowerCase();
            spigotMatcher.appendReplacement(sb1, Matcher.quoteReplacement("<#" + rawDigits + ">"));
        }
        spigotMatcher.appendTail(sb1);

        // Convert &#RRGGBB / §#RRGGBB -> <#rrggbb>
        Matcher hexMatcher = AMPERSAND_HEX_PATTERN.matcher(sb1.toString());
        StringBuilder sb2 = new StringBuilder();
        while (hexMatcher.find()) {
            String replacement = "<#" + hexMatcher.group(1).toLowerCase() + ">";
            hexMatcher.appendReplacement(sb2, Matcher.quoteReplacement(replacement));
        }
        hexMatcher.appendTail(sb2);

        // Convert &0-9, &a-f, &k-o, &r -> MiniMessage tags
        Matcher legacyMatcher = LEGACY_CODE_PATTERN.matcher(sb2.toString());
        StringBuilder sb3 = new StringBuilder();
        while (legacyMatcher.find()) {
            char code = Character.toLowerCase(legacyMatcher.group(1).charAt(0));
            String tag = LEGACY_TO_MINIMESSAGE.get(code);
            if (tag != null) {
                legacyMatcher.appendReplacement(sb3, Matcher.quoteReplacement(tag));
            }
        }
        legacyMatcher.appendTail(sb3);

        return sb3.toString();
    }

    /**
     * Strip invalid trailing tokens (such as #N from old ColorUtil syntax) inside <gradient:...> tags.
     */
    private static String normalizeGradientTags(String text) {
        Matcher matcher = GRADIENT_OPEN_PATTERN.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String body = matcher.group(1);
            String[] tokens = body.split(":");
            List<String> validTokens = new ArrayList<>(tokens.length);
            for (String raw : tokens) {
                String token = raw.trim();
                if (token.isEmpty()) {
                    continue;
                }
                if (token.startsWith("#")) {
                    if (HEX_TOKEN_PATTERN.matcher(token).matches()) {
                        validTokens.add(expandShortHex(token));
                    }
                    // Ignore invalid # tokens like #N
                } else {
                    validTokens.add(token);
                }
            }
            String replacement;
            if (validTokens.isEmpty()) {
                replacement = "<gradient:" + body + ">";
            } else if (validTokens.size() == 1 && validTokens.get(0).startsWith("#")) {
                replacement = "<" + validTokens.get(0) + ">";
            } else {
                replacement = "<gradient:" + String.join(":", validTokens) + ">";
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String expandShortHex(String hex) {
        if (hex.length() == 4) {
            char r = hex.charAt(1);
            char g = hex.charAt(2);
            char b = hex.charAt(3);
            return "#" + r + r + g + g + b + b;
        }
        return hex;
    }
}
