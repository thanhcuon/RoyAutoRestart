package com.github.athanh.royAutoRestart.commands;

import com.github.athanh.royAutoRestart.scheduler.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.SimplePluginManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Dynamically registers and unregisters custom command aliases from config.yml
 * onto Bukkit's CommandMap with conflict safety and Folia support.
 */
public class AliasManager {

    private static final Pattern VALID_ALIAS_PATTERN = Pattern.compile("^[a-z0-9_-]+$");
    private static final String MAIN_COMMAND = "royautorestart";

    private final Plugin plugin;
    private final TaskScheduler scheduler;
    private final Set<String> registeredAliases = new HashSet<>();

    public AliasManager(Plugin plugin, TaskScheduler scheduler) {
        this.plugin = plugin;
        this.scheduler = scheduler;
    }

    /**
     * Register validated command aliases onto Bukkit's CommandMap.
     * Skips invalid aliases and aliases already owned by another plugin.
     *
     * @param rawAliases list of alias strings from config.yml
     */
    public void registerAliases(List<String> rawAliases) {
        if (rawAliases == null || rawAliases.isEmpty()) {
            return;
        }

        PluginCommand mainCommand = Bukkit.getPluginCommand(MAIN_COMMAND);
        if (mainCommand == null) {
            plugin.getLogger().warning("[RoyAutoRestart] Main command '/" + MAIN_COMMAND + "' not found; skipping alias registration.");
            return;
        }

        Map<String, Command> knownCommands = getKnownCommands();
        if (knownCommands == null) {
            plugin.getLogger().warning("[RoyAutoRestart] Could not access Bukkit CommandMap; dynamic aliases disabled.");
            return;
        }

        Set<String> sanitized = sanitizeAliases(rawAliases);
        if (sanitized.isEmpty()) {
            return;
        }

        String fallbackPrefix = plugin.getName().toLowerCase(Locale.ROOT);
        int registeredCount = 0;

        for (String alias : sanitized) {
            Command existing = knownCommands.get(alias);
            if (existing != null) {
                if (isOwnCommand(existing, mainCommand)) {
                    // Already registered to our plugin (e.g. "rar" from plugin.yml)
                    continue;
                }
                plugin.getLogger().warning("[RoyAutoRestart] Cannot register command alias '/" + alias
                        + "' because it conflicts with an existing command (" + existing.getName() + ").");
                continue;
            }

            knownCommands.put(alias, mainCommand);
            registeredAliases.add(alias);

            String namespaced = fallbackPrefix + ":" + alias;
            if (!knownCommands.containsKey(namespaced)) {
                knownCommands.put(namespaced, mainCommand);
                registeredAliases.add(namespaced);
            }
            registeredCount++;
        }

        if (registeredCount > 0) {
            plugin.getLogger().info("[RoyAutoRestart] Registered " + registeredCount + " dynamic command alias(es).");
        }
    }

    /**
     * Unregister all dynamically registered aliases from Bukkit's CommandMap.
     */
    public void unregisterAll() {
        if (registeredAliases.isEmpty()) {
            return;
        }

        Map<String, Command> knownCommands = getKnownCommands();
        PluginCommand mainCommand = Bukkit.getPluginCommand(MAIN_COMMAND);

        if (knownCommands != null) {
            for (String alias : registeredAliases) {
                Command current = knownCommands.get(alias);
                if (current != null && (mainCommand == null || isOwnCommand(current, mainCommand))) {
                    knownCommands.remove(alias);
                }
            }
        }
        registeredAliases.clear();
    }

    /**
     * Reload dynamic aliases: unregister previous ones, register new ones,
     * and refresh command trees for online players.
     *
     * @param rawAliases list of alias strings from config.yml
     */
    public void reloadAliases(List<String> rawAliases) {
        unregisterAll();
        registerAliases(rawAliases);
        syncCommandsForOnlinePlayers();
    }

    /**
     * Safely calls player.updateCommands() for all online players
     * using entity-region scheduling on Folia or main-thread scheduling on Bukkit.
     */
    public void syncCommandsForOnlinePlayers() {
        Collection<? extends Player> players = Bukkit.getOnlinePlayers();
        if (players.isEmpty() || scheduler == null) {
            return;
        }
        for (Player player : players) {
            scheduler.runAtEntity(player, () -> {
                if (player.isOnline()) {
                    player.updateCommands();
                }
            });
        }
    }

    /**
     * Returns an unmodifiable view of currently registered dynamic aliases.
     */
    public Set<String> getRegisteredAliases() {
        return Collections.unmodifiableSet(registeredAliases);
    }

    private Set<String> sanitizeAliases(List<String> rawAliases) {
        Set<String> result = new LinkedHashSet<>();
        for (String raw : rawAliases) {
            if (raw == null) {
                continue;
            }
            String cleaned = raw.trim().toLowerCase(Locale.ROOT);
            while (cleaned.startsWith("/")) {
                cleaned = cleaned.substring(1).trim();
            }
            if (cleaned.isEmpty() || cleaned.equals(MAIN_COMMAND)) {
                continue;
            }
            if (!VALID_ALIAS_PATTERN.matcher(cleaned).matches()) {
                plugin.getLogger().warning("[RoyAutoRestart] Ignoring invalid command alias: '" + raw + "'");
                continue;
            }
            result.add(cleaned);
        }
        return result;
    }

    private boolean isOwnCommand(Command cmd, PluginCommand mainCommand) {
        if (cmd == mainCommand) {
            return true;
        }
        if (cmd instanceof PluginCommand pc) {
            return pc.getPlugin().equals(plugin);
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Command> getKnownCommands() {
        CommandMap commandMap = resolveCommandMap();
        if (commandMap == null) {
            return null;
        }

        // Paper 1.20.5+ exposes getKnownCommands() directly on CommandMap
        try {
            Method getKnown = commandMap.getClass().getMethod("getKnownCommands");
            Object result = getKnown.invoke(commandMap);
            if (result instanceof Map<?, ?>) {
                return (Map<String, Command>) result;
            }
        } catch (ReflectiveOperationException ignored) {
        }

        // Fallback to SimpleCommandMap.knownCommands field
        Class<?> clazz = commandMap.getClass();
        while (clazz != null) {
            try {
                Field field = clazz.getDeclaredField("knownCommands");
                field.setAccessible(true);
                Object result = field.get(commandMap);
                if (result instanceof Map<?, ?>) {
                    return (Map<String, Command>) result;
                }
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }
        return null;
    }

    private CommandMap resolveCommandMap() {
        // Paper 1.19+ exposes Bukkit.getCommandMap()
        try {
            Method getCommandMap = Bukkit.class.getMethod("getCommandMap");
            Object map = getCommandMap.invoke(null);
            if (map instanceof CommandMap cm) {
                return cm;
            }
        } catch (ReflectiveOperationException ignored) {
        }

        // Spigot / older Paper: SimplePluginManager.commandMap
        try {
            if (Bukkit.getPluginManager() instanceof SimplePluginManager spm) {
                Field field = SimplePluginManager.class.getDeclaredField("commandMap");
                field.setAccessible(true);
                Object map = field.get(spm);
                if (map instanceof CommandMap cm) {
                    return cm;
                }
            }
        } catch (ReflectiveOperationException ignored) {
        }

        // Generic Server#getCommandMap fallback
        try {
            Method getCommandMap = Bukkit.getServer().getClass().getMethod("getCommandMap");
            Object map = getCommandMap.invoke(Bukkit.getServer());
            if (map instanceof CommandMap cm) {
                return cm;
            }
        } catch (ReflectiveOperationException ignored) {
        }

        return null;
    }
}
