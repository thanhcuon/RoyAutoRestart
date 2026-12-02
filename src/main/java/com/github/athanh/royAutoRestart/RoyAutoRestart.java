package com.github.athanh.royAutoRestart;

import com.github.athanh.royAutoRestart.commands.AliasManager;
import com.github.athanh.royAutoRestart.commands.RoyAutoRestartCommand;
import com.github.athanh.royAutoRestart.config.ConfigManager;
import com.github.athanh.royAutoRestart.config.LanguageManager;
import com.github.athanh.royAutoRestart.manager.DiscordManager;
import com.github.athanh.royAutoRestart.manager.RestartManager;
import com.github.athanh.royAutoRestart.papi.RestartPlaceholders;
import com.github.athanh.royAutoRestart.scheduler.TaskScheduler;
import com.github.athanh.royAutoRestart.utils.VersionChecker;
import lombok.Getter;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

@Getter
public final class RoyAutoRestart extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 35856;
    private static final String BUNGEECORD_CHANNEL = "BungeeCord";

    private BukkitAudiences adventure;
    private TaskScheduler taskScheduler;
    private LanguageManager languageManager;
    private ConfigManager configManager;
    private DiscordManager discordManager;
    private RestartManager restartManager;
    private AliasManager aliasManager;
    private VersionChecker versionChecker;
    private Metrics metrics;
    private RestartPlaceholders placeholderExpansion;
    private boolean bungeeChannelRegistered = false;

    @Override
    public void onEnable() {
        // 1. Initialize Adventure BukkitAudiences (Spigot, Bukkit, Paper, Purpur, Folia)
        this.adventure = BukkitAudiences.create(this);

        // 2. Initialize Scheduler Abstraction
        this.taskScheduler = TaskScheduler.create(this);

        // 3. Initialize Language, Config, Discord, and VersionChecker
        this.languageManager = new LanguageManager(this);
        this.configManager = new ConfigManager(this, languageManager);
        this.discordManager = new DiscordManager(this, configManager.getDiscordConfig(), configManager.getZoneId());
        this.versionChecker = new VersionChecker(this);
        this.versionChecker.setEnabled(configManager.isUpdateCheckerEnabled());

        // 4. Register BungeeCord outgoing channel if enabled
        syncBungeeChannel();

        // 5. Initialize Restart Manager
        this.restartManager = new RestartManager(this, configManager, languageManager, discordManager, taskScheduler);

        // 6. Register main command, tab completer, and dynamic aliases
        RoyAutoRestartCommand mainCommand = new RoyAutoRestartCommand(this);
        PluginCommand cmd = getCommand("royautorestart");
        if (cmd != null) {
            cmd.setExecutor(mainCommand);
            cmd.setTabCompleter(mainCommand);
        }

        this.aliasManager = new AliasManager(this, taskScheduler);
        this.aliasManager.registerAliases(configManager.getCommandAliases());

        // 7. Register PlaceholderAPI expansion if available
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            this.placeholderExpansion = new RestartPlaceholders(this);
            this.placeholderExpansion.register();
            getLogger().info("[RoyAutoRestart] PlaceholderAPI expansion registered successfully.");
        }

        // 8. Initialize bStats Metrics
        try {
            this.metrics = new Metrics(this, BSTATS_PLUGIN_ID);
        } catch (Throwable t) {
            getLogger().log(Level.WARNING, "[RoyAutoRestart] Failed to initialize bStats metrics.", t);
        }

        getLogger().info("[RoyAutoRestart] Plugin v" + getDescription().getVersion() + " enabled successfully! Active schedules: " + configManager.getRestartTimes().size());
    }

    @Override
    public void onDisable() {
        if (restartManager != null) {
            restartManager.shutdown();
            restartManager = null;
        }
        if (taskScheduler != null) {
            taskScheduler.cancelAll();
        }
        if (aliasManager != null) {
            aliasManager.unregisterAll();
            aliasManager = null;
        }
        unregisterBungeeChannel();
        if (placeholderExpansion != null) {
            try {
                placeholderExpansion.unregister();
            } catch (Throwable ignored) {}
            placeholderExpansion = null;
        }
        if (metrics != null) {
            try {
                metrics.shutdown();
            } catch (Throwable ignored) {}
            metrics = null;
        }
        if (discordManager != null) {
            discordManager.shutdown();
            discordManager = null;
        }
        if (adventure != null) {
            adventure.close();
            adventure = null;
        }
        getLogger().info("[RoyAutoRestart] Plugin disabled.");
    }

    /**
     * Reload all configuration files, language files, aliases, and schedules cleanly.
     */
    public void reloadConfiguration() {
        if (restartManager != null) {
            restartManager.shutdown();
        }
        if (taskScheduler != null) {
            taskScheduler.cancelAll();
        }

        configManager.load();

        if (versionChecker != null) {
            versionChecker.setEnabled(configManager.isUpdateCheckerEnabled());
            versionChecker.clearCache();
        }

        discordManager.loadConfig(configManager.getDiscordConfig(), configManager.getZoneId());
        syncBungeeChannel();

        if (aliasManager != null) {
            aliasManager.reloadAliases(configManager.getCommandAliases());
        }

        restartManager = new RestartManager(this, configManager, languageManager, discordManager, taskScheduler);

        getLogger().info("[RoyAutoRestart] Configuration reloaded successfully.");
    }

    private void syncBungeeChannel() {
        if (configManager.isBungeecordEnabled()) {
            if (!bungeeChannelRegistered) {
                getServer().getMessenger().registerOutgoingPluginChannel(this, BUNGEECORD_CHANNEL);
                bungeeChannelRegistered = true;
                getLogger().info("[RoyAutoRestart] BungeeCord messaging channel registered.");
            }
        } else {
            unregisterBungeeChannel();
        }
    }

    private void unregisterBungeeChannel() {
        if (bungeeChannelRegistered) {
            try {
                getServer().getMessenger().unregisterOutgoingPluginChannel(this, BUNGEECORD_CHANNEL);
            } catch (Throwable ignored) {}
            bungeeChannelRegistered = false;
        }
    }
}
