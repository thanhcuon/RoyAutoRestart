package com.github.athanh.royAutoRestart.utils;

import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Locale;
import java.util.logging.Level;

/**
 * Server utility providing multi-version compatible and safe operations
 * for Spigot, Paper, Purpur, Leaf, Folia and versions 1.18.x to 26.3.
 */
public final class ServerUtil {

    private ServerUtil() {
        // Private constructor
    }

    /**
     * Send a message to a CommandSender using Adventure if available, falling back to legacy colorize.
     */
    public static void sendMessage(CommandSender sender, BukkitAudiences adventure, String message) {
        if (sender == null || message == null || message.isEmpty()) {
            return;
        }
        if (adventure != null) {
            try {
                adventure.sender(sender).sendMessage(ColorUtil.toComponent(message));
                return;
            } catch (Throwable ignored) {}
        }
        sender.sendMessage(ColorUtil.colorize(message));
    }

    /**
     * Send a Component message to a CommandSender using Adventure if available.
     */
    public static void sendMessage(CommandSender sender, BukkitAudiences adventure, Component component) {
        if (sender == null || component == null) {
            return;
        }
        if (adventure != null) {
            try {
                adventure.sender(sender).sendMessage(component);
                return;
            } catch (Throwable ignored) {}
        }
        String plain = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().serialize(component);
        sender.sendMessage(plain);
    }

    /**
     * Broadcast a message to all players and console using Adventure if available, falling back to legacy colorize.
     */
    public static void broadcast(BukkitAudiences adventure, String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        if (adventure != null) {
            try {
                adventure.all().sendMessage(ColorUtil.toComponent(message));
                return;
            } catch (Throwable ignored) {}
        }
        Bukkit.broadcastMessage(ColorUtil.colorize(message));
    }

    /**
     * Broadcast a Component to all players and console using Adventure if available.
     */
    public static void broadcast(BukkitAudiences adventure, Component component) {
        if (component == null) {
            return;
        }
        if (adventure != null) {
            try {
                adventure.all().sendMessage(component);
                return;
            } catch (Throwable ignored) {}
        }
        String legacy = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().serialize(component);
        Bukkit.broadcastMessage(legacy);
    }

    /**
     * Send Title and Subtitle safely to a player (legacy fallback).
     */
    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        sendTitle(player, null, title, subtitle, fadeIn, stay, fadeOut);
    }

    /**
     * Send Title and Subtitle safely to a player using Adventure if available.
     */
    public static void sendTitle(Player player, BukkitAudiences adventure, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        if (player == null || !player.isOnline()) {
            return;
        }
        if (adventure != null) {
            try {
                Title.Times times = Title.Times.times(
                        Duration.ofMillis(Math.max(0, fadeIn) * 50L),
                        Duration.ofMillis(Math.max(0, stay) * 50L),
                        Duration.ofMillis(Math.max(0, fadeOut) * 50L)
                );
                Title advTitle = Title.title(
                        ColorUtil.toComponent(title != null ? title : ""),
                        ColorUtil.toComponent(subtitle != null ? subtitle : ""),
                        times
                );
                adventure.player(player).showTitle(advTitle);
                return;
            } catch (Throwable ignored) {}
        }
        try {
            player.sendTitle(
                    title != null ? ColorUtil.colorize(title) : "",
                    subtitle != null ? ColorUtil.colorize(subtitle) : "",
                    Math.max(0, fadeIn),
                    Math.max(0, stay),
                    Math.max(0, fadeOut)
            );
        } catch (Throwable t) {
            try {
                player.sendMessage((title != null ? ColorUtil.colorize(title) : "") + " " + (subtitle != null ? ColorUtil.colorize(subtitle) : ""));
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Send Action Bar safely to a player (legacy fallback).
     */
    public static void sendActionBar(Player player, String message) {
        sendActionBar(player, null, message);
    }

    /**
     * Send Action Bar safely to a player using Adventure if available.
     */
    public static void sendActionBar(Player player, BukkitAudiences adventure, String message) {
        if (player == null || !player.isOnline() || message == null || message.isEmpty()) {
            return;
        }
        if (adventure != null) {
            try {
                adventure.player(player).sendActionBar(ColorUtil.toComponent(message));
                return;
            } catch (Throwable ignored) {}
        }
        try {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(ColorUtil.colorize(message)));
        } catch (Throwable t) {
            try {
                player.sendMessage(ColorUtil.colorize(message));
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Play sound safely to a player with Registry.SOUNDS / NamespacedKey and Sound.valueOf fallback.
     */
    public static void playSound(Player player, String soundName, float volume, float pitch) {
        if (player == null || !player.isOnline() || soundName == null || soundName.trim().isEmpty()) {
            return;
        }
        Sound sound = resolveSound(soundName);
        if (sound == null) {
            sound = resolveSound("BLOCK_NOTE_BLOCK_PLING");
        }
        if (sound != null) {
            try {
                player.playSound(player.getLocation(), sound, volume, pitch);
            } catch (Throwable ignored) {}
        }
    }

    private static Sound resolveSound(String soundName) {
        String trimmed = soundName.trim();

        // 1. Try Registry.SOUNDS with NamespacedKey (handles "minecraft:block.note_block.pling" or "block.note_block.pling")
        if (trimmed.contains(":") || trimmed.contains(".")) {
            try {
                NamespacedKey key = trimmed.contains(":")
                        ? NamespacedKey.fromString(trimmed.toLowerCase(Locale.ROOT))
                        : NamespacedKey.minecraft(trimmed.toLowerCase(Locale.ROOT));
                if (key != null) {
                    Sound regSound = Registry.SOUNDS.get(key);
                    if (regSound != null) {
                        return regSound;
                    }
                }
            } catch (Throwable ignored) {}
        }

        // 2. Try Sound.valueOf (works on 1.18-1.21+ for enum names like BLOCK_NOTE_BLOCK_PLING)
        try {
            return Sound.valueOf(trimmed.toUpperCase(Locale.ROOT).replace('.', '_'));
        } catch (Throwable ignored) {}

        // 3. Fallback: try NamespacedKey directly in lowercase
        try {
            NamespacedKey key = NamespacedKey.minecraft(trimmed.toLowerCase(Locale.ROOT));
            return Registry.SOUNDS.get(key);
        } catch (Throwable ignored) {}

        return null;
    }

    /**
     * Save all loaded worlds safely.
     */
    public static void saveWorlds() {
        try {
            for (World world : Bukkit.getWorlds()) {
                if (world != null) {
                    world.save();
                }
            }
        } catch (Throwable t) {
            Bukkit.getLogger().log(Level.WARNING, "[RoyAutoRestart] Error while saving worlds: " + t.getMessage(), t);
        }
    }

    /**
     * Kick player safely with a message.
     */
    public static void kickPlayer(Player player, String message) {
        if (player == null || !player.isOnline()) {
            return;
        }
        try {
            player.kickPlayer(ColorUtil.colorize(message != null ? message : "Server is restarting."));
        } catch (Throwable t) {
            try {
                player.kickPlayer("Server restarting.");
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Execute server restart or shutdown command safely.
     */
    public static void restartServer(String restartCommand) {
        Bukkit.getLogger().info("[RoyAutoRestart] Executing server restart...");

        if (restartCommand == null || restartCommand.trim().isEmpty() || restartCommand.equalsIgnoreCase("restart")) {
            try {
                Bukkit.spigot().restart();
                return;
            } catch (Throwable ignored) {
                // Bukkit.spigot().restart() might not be supported or failed, fallback to command
            }
        }

        String cmd = (restartCommand != null && !restartCommand.trim().isEmpty()) ? restartCommand.trim() : "restart";
        try {
            boolean dispatched = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            if (!dispatched) {
                Bukkit.shutdown();
            }
        } catch (Throwable t) {
            Bukkit.getLogger().log(Level.SEVERE, "[RoyAutoRestart] Failed to dispatch restart command, invoking Bukkit.shutdown()", t);
            try {
                Bukkit.shutdown();
            } catch (Throwable ignored) {}
        }
    }
}
