package com.github.athanh.royAutoRestart.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Comment-preserving YAML configuration updater.
 * Reads the default resource from the plugin JAR and inserts/appends any missing keys
 * (along with their comments) into the target file without overwriting existing user values
 * or stripping existing comments.
 */
public final class ConfigUpdater {

    private static final Pattern KEY_LINE_PATTERN = Pattern.compile("^(\\s*)([A-Za-z0-9_\\-.\"'/]+):(?:\\s(.*))?$");

    private ConfigUpdater() {
        // Utility class
    }

    /**
     * Update {@code targetFile} with any keys present in {@code resourcePath} that are missing
     * from {@code targetFile}, preserving all existing values and comments.
     *
     * @param plugin       Plugin instance owning the resource
     * @param resourcePath Resource path inside the JAR (e.g. "config.yml")
     * @param targetFile   Target file in the plugin data folder
     */
    public static void update(Plugin plugin, String resourcePath, File targetFile) {
        if (plugin == null || resourcePath == null || targetFile == null) {
            return;
        }

        if (!targetFile.exists()) {
            plugin.saveResource(resourcePath, false);
            return;
        }

        List<String> defaultLines;
        try (InputStream in = plugin.getResource(resourcePath)) {
            if (in == null) {
                return;
            }
            defaultLines = readAllLines(in);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "[RoyAutoRestart] Failed to read default resource '" + resourcePath + "'", e);
            return;
        }

        List<String> targetLines;
        try {
            targetLines = new ArrayList<>(Files.readAllLines(targetFile.toPath(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "[RoyAutoRestart] Failed to read target config '" + targetFile.getName() + "'", e);
            return;
        }

        YamlConfiguration defaultYaml = YamlConfiguration.loadConfiguration(new StringReader(String.join("\n", defaultLines)));
        YamlConfiguration existingYaml = YamlConfiguration.loadConfiguration(new StringReader(String.join("\n", targetLines)));

        // Quick check: if no keys are missing, do not touch the file
        boolean hasMissing = false;
        for (String key : defaultYaml.getKeys(true)) {
            if (!existingYaml.contains(key)) {
                hasMissing = true;
                break;
            }
        }
        if (!hasMissing) {
            return;
        }

        List<YamlEntry> defaultEntries = parseEntries(defaultLines);
        Set<String> handledPrefixes = new HashSet<>();
        boolean modified = false;

        for (int i = 0; i < defaultEntries.size(); i++) {
            YamlEntry entry = defaultEntries.get(i);
            if (isCoveredByPrefix(entry.path, handledPrefixes)) {
                continue;
            }
            if (existingYaml.contains(entry.path)) {
                continue;
            }

            // Collect the block to insert: if this is a missing section, include all its child lines too
            List<String> linesToInsert = new ArrayList<>(entry.blockLines);
            if (entry.isSection) {
                handledPrefixes.add(entry.path + ".");
                for (int j = i + 1; j < defaultEntries.size(); j++) {
                    YamlEntry child = defaultEntries.get(j);
                    if (!child.path.startsWith(entry.path + ".")) {
                        break;
                    }
                    linesToInsert.addAll(child.blockLines);
                }
            }

            if (insertMissingBlock(targetLines, entry.parentPath, linesToInsert)) {
                modified = true;
            }
        }

        if (!modified) {
            return;
        }

        String updatedContent = String.join("\n", targetLines) + "\n";
        try {
            // Validate YAML syntax before writing to disk
            YamlConfiguration validation = new YamlConfiguration();
            validation.loadFromString(updatedContent);
            Files.writeString(targetFile.toPath(), updatedContent, StandardCharsets.UTF_8);
            plugin.getLogger().info("[RoyAutoRestart] Updated '" + targetFile.getName() + "' with new default configuration keys.");
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "[RoyAutoRestart] Skipped auto-updating '" + targetFile.getName() + "' to avoid YAML syntax issues: " + e.getMessage(), e);
        }
    }

    private static boolean isCoveredByPrefix(String path, Set<String> prefixes) {
        for (String prefix : prefixes) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean insertMissingBlock(List<String> targetLines, String parentPath, List<String> blockLines) {
        if (blockLines.isEmpty()) {
            return false;
        }

        if (parentPath == null || parentPath.isEmpty()) {
            // Top-level key/section: append at the end of file with a blank line separator
            if (!targetLines.isEmpty() && !targetLines.get(targetLines.size() - 1).trim().isEmpty()) {
                targetLines.add("");
            }
            targetLines.addAll(trimLeadingBlankLines(blockLines));
            return true;
        }

        int insertIndex = findSectionEndIndex(targetLines, parentPath);
        if (insertIndex == -1) {
            // Parent not found in targetLines (should not happen if parents are processed first)
            if (!targetLines.isEmpty() && !targetLines.get(targetLines.size() - 1).trim().isEmpty()) {
                targetLines.add("");
            }
            targetLines.addAll(blockLines);
            return true;
        }

        targetLines.addAll(insertIndex, blockLines);
        return true;
    }

    /**
     * Find the line index immediately after the last line belonging to {@code parentPath}.
     */
    private static int findSectionEndIndex(List<String> lines, String parentPath) {
        Deque<IndentNode> stack = new ArrayDeque<>();
        int parentIndent = -1;
        int parentLineIndex = -1;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("-")) {
                continue;
            }

            Matcher matcher = KEY_LINE_PATTERN.matcher(line);
            if (!matcher.matches()) {
                continue;
            }

            int indent = matcher.group(1).length();
            String key = stripQuotes(matcher.group(2));

            while (!stack.isEmpty() && stack.peek().indent >= indent) {
                stack.pop();
            }

            String fullPath = stack.isEmpty() ? key : stack.peek().path + "." + key;

            if (parentLineIndex != -1 && indent <= parentIndent) {
                // We exited the parent section; insert before any trailing blank/comment lines of the next sibling
                int idx = i;
                while (idx > parentLineIndex + 1 && lines.get(idx - 1).trim().isEmpty()) {
                    idx--;
                }
                return idx;
            }

            stack.push(new IndentNode(indent, fullPath));

            if (fullPath.equals(parentPath)) {
                parentIndent = indent;
                parentLineIndex = i;
            }
        }

        if (parentLineIndex != -1) {
            int idx = lines.size();
            while (idx > parentLineIndex + 1 && lines.get(idx - 1).trim().isEmpty()) {
                idx--;
            }
            return idx;
        }
        return -1;
    }

    private static List<YamlEntry> parseEntries(List<String> lines) {
        List<YamlEntry> entries = new ArrayList<>();
        Deque<IndentNode> stack = new ArrayDeque<>();
        List<String> pendingComments = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String trimmed = line.trim();

            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                pendingComments.add(line);
                continue;
            }

            if (trimmed.startsWith("-")) {
                // List item belonging to previous entry
                if (!entries.isEmpty()) {
                    entries.get(entries.size() - 1).blockLines.addAll(pendingComments);
                    entries.get(entries.size() - 1).blockLines.add(line);
                }
                pendingComments.clear();
                continue;
            }

            Matcher matcher = KEY_LINE_PATTERN.matcher(line);
            if (!matcher.matches()) {
                // Continuation of a multiline scalar or unknown line
                if (!entries.isEmpty()) {
                    entries.get(entries.size() - 1).blockLines.addAll(pendingComments);
                    entries.get(entries.size() - 1).blockLines.add(line);
                }
                pendingComments.clear();
                continue;
            }

            int indent = matcher.group(1).length();
            String key = stripQuotes(matcher.group(2));
            String rest = matcher.group(3);
            boolean hasInlineValue = rest != null && !rest.trim().isEmpty() && !rest.trim().startsWith("#");

            while (!stack.isEmpty() && stack.peek().indent >= indent) {
                stack.pop();
            }

            String parentPath = stack.isEmpty() ? "" : stack.peek().path;
            String fullPath = parentPath.isEmpty() ? key : parentPath + "." + key;

            boolean isSection = !hasInlineValue && isNextKeyIndented(lines, i + 1, indent);

            List<String> block = new ArrayList<>(pendingComments);
            block.add(line);
            pendingComments.clear();

            entries.add(new YamlEntry(fullPath, parentPath, block, isSection));
            stack.push(new IndentNode(indent, fullPath));
        }

        return entries;
    }

    private static boolean isNextKeyIndented(List<String> lines, int startIdx, int currentIndent) {
        for (int i = startIdx; i < lines.size(); i++) {
            String line = lines.get(i);
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            if (trimmed.startsWith("-")) {
                return false;
            }
            Matcher matcher = KEY_LINE_PATTERN.matcher(line);
            if (matcher.matches()) {
                return matcher.group(1).length() > currentIndent;
            }
            return false;
        }
        return false;
    }

    private static List<String> trimLeadingBlankLines(List<String> lines) {
        int start = 0;
        while (start < lines.size() && lines.get(start).trim().isEmpty()) {
            start++;
        }
        return new ArrayList<>(lines.subList(start, lines.size()));
    }

    private static String stripQuotes(String key) {
        if ((key.startsWith("'") && key.endsWith("'")) || (key.startsWith("\"") && key.endsWith("\""))) {
            if (key.length() >= 2) {
                return key.substring(1, key.length() - 1);
            }
        }
        return key;
    }

    private static List<String> readAllLines(InputStream in) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        }
        return lines;
    }

    private static final class IndentNode {
        final int indent;
        final String path;

        IndentNode(int indent, String path) {
            this.indent = indent;
            this.path = path;
        }
    }

    private static final class YamlEntry {
        final String path;
        final String parentPath;
        final List<String> blockLines;
        final boolean isSection;

        YamlEntry(String path, String parentPath, List<String> blockLines, boolean isSection) {
            this.path = path;
            this.parentPath = parentPath;
            this.blockLines = blockLines;
            this.isSection = isSection;
        }
    }
}
