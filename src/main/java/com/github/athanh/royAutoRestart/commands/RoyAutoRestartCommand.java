package com.github.athanh.royAutoRestart.commands;

import com.github.athanh.royAutoRestart.RoyAutoRestart;
import com.github.athanh.royAutoRestart.config.LanguageManager;
import com.github.athanh.royAutoRestart.utils.ColorUtil;
import com.github.athanh.royAutoRestart.utils.VersionChecker;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Handles /royautorestart (/rar) commands.
 */
public class RoyAutoRestartCommand implements CommandExecutor, TabCompleter {

    private final RoyAutoRestart plugin;

    public RoyAutoRestartCommand(RoyAutoRestart plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender, label);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "reload": {
                if (!hasPermission(sender, "royautorestart.reload")) {
                    sendLang(sender, "messages.commands.no-permission");
                    return true;
                }
                plugin.reloadConfiguration();
                sendLang(sender, "messages.commands.reload-success");
                break;
            }

            case "start": {
                if (!hasPermission(sender, "royautorestart.start")) {
                    sendLang(sender, "messages.commands.no-permission");
                    return true;
                }

                if (args.length < 2) {
                    sendLang(sender, "messages.commands.invalid-command", "%label%", label);
                    return true;
                }

                int time;
                try {
                    time = Integer.parseInt(args[1]);
                    if (time <= 0) {
                        sendLang(sender, "messages.commands.invalid-time");
                        return true;
                    }
                } catch (NumberFormatException e) {
                    sendLang(sender, "messages.commands.invalid-time");
                    return true;
                }

                String customMsg = null;
                int delay = 0;

                if (args.length >= 3) {
                    if (args.length >= 4) {
                        try {
                            delay = Integer.parseInt(args[args.length - 1]);
                            StringBuilder msgBuilder = new StringBuilder();
                            for (int i = 2; i < args.length - 1; i++) {
                                msgBuilder.append(args[i]).append(" ");
                            }
                            customMsg = msgBuilder.toString().trim();
                        } catch (NumberFormatException e) {
                            StringBuilder msgBuilder = new StringBuilder();
                            for (int i = 2; i < args.length; i++) {
                                msgBuilder.append(args[i]).append(" ");
                            }
                            customMsg = msgBuilder.toString().trim();
                        }
                    } else {
                        try {
                            delay = Integer.parseInt(args[2]);
                        } catch (NumberFormatException e) {
                            customMsg = args[2];
                        }
                    }
                }

                if (plugin.getRestartManager().isRestarting()) {
                    sendLang(sender, "messages.commands.already-restarting");
                    return true;
                }

                boolean started = plugin.getRestartManager().startManualRestart(time, customMsg, delay);
                if (started) {
                    sendLang(sender, "messages.commands.start-success", "%time%", String.valueOf(time));
                }
                break;
            }

            case "cancel":
            case "stop": {
                if (!hasPermission(sender, "royautorestart.cancel")) {
                    sendLang(sender, "messages.commands.no-permission");
                    return true;
                }

                if (!plugin.getRestartManager().isRestarting()) {
                    sendLang(sender, "messages.commands.not-restarting");
                    return true;
                }

                plugin.getRestartManager().cancelRestart();
                break;
            }

            case "infotime":
            case "info":
            case "next": {
                if (!hasPermission(sender, "royautorestart.infotime")) {
                    sendLang(sender, "messages.commands.no-permission");
                    return true;
                }

                sendRaw(sender, plugin.getRestartManager().getNextRestartInfo());
                break;
            }

            case "version":
            case "ver": {
                if (!hasPermission(sender, "royautorestart.version")) {
                    sendLang(sender, "messages.commands.no-permission");
                    return true;
                }
                handleVersion(sender);
                break;
            }

            case "help":
            default: {
                sendHelp(sender, label);
                break;
            }
        }

        return true;
    }

    private void handleVersion(CommandSender sender) {
        VersionChecker versionChecker = plugin.getVersionChecker();
        if (versionChecker == null) {
            sendLang(sender, "messages.commands.version.error");
            return;
        }

        sendLang(sender, "messages.commands.version.checking");

        versionChecker.checkAsync().thenAccept(result -> {
            if (sender instanceof Player player && !player.isOnline()) {
                return;
            }
            switch (result.status()) {
                case UP_TO_DATE -> sendLang(sender, "messages.commands.version.up-to-date",
                        "%current%", result.currentVersion());
                case OUTDATED -> sendLang(sender, "messages.commands.version.outdated",
                        "%current%", result.currentVersion(),
                        "%latest%", result.latestVersion(),
                        "%url%", VersionChecker.RESOURCE_URL);
                case AHEAD -> sendLang(sender, "messages.commands.version.ahead",
                        "%current%", result.currentVersion(),
                        "%latest%", result.latestVersion());
                case ERROR -> sendLang(sender, "messages.commands.version.error");
            }
        });
    }

    private void sendHelp(CommandSender sender, String label) {
        LanguageManager lang = plugin.getLanguageManager();
        BukkitAudiences adventure = plugin.getAdventure();
        if (adventure != null) {
            List<net.kyori.adventure.text.Component> helpComponents = lang.getComponentList("messages.commands.help", "%label%", label);
            if (helpComponents.isEmpty()) {
                sendLang(sender, "messages.commands.invalid-command", "%label%", label);
            } else {
                var audience = adventure.sender(sender);
                for (net.kyori.adventure.text.Component line : helpComponents) {
                    audience.sendMessage(line);
                }
            }
            return;
        }
        List<String> helpLines = lang.getMessageList("messages.commands.help", "%label%", label);
        if (helpLines.isEmpty()) {
            sendLang(sender, "messages.commands.invalid-command", "%label%", label);
        } else {
            for (String line : helpLines) {
                sender.sendMessage(line);
            }
        }
    }

    private boolean hasPermission(CommandSender sender, String permission) {
        return sender.hasPermission(permission) || sender.hasPermission("royautorestart.admin");
    }

    private void sendLang(CommandSender sender, String path, Object... placeholders) {
        LanguageManager lang = plugin.getLanguageManager();
        String raw = lang.getRaw(path, "");
        if (raw == null || raw.isEmpty()) {
            return;
        }
        if (placeholders != null && placeholders.length >= 2) {
            for (int i = 0; i < placeholders.length - 1; i += 2) {
                raw = raw.replace(String.valueOf(placeholders[i]), String.valueOf(placeholders[i + 1]));
            }
        }
        sendRaw(sender, raw);
    }

    private void sendRaw(CommandSender sender, String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        BukkitAudiences adventure = plugin.getAdventure();
        if (adventure != null) {
            adventure.sender(sender).sendMessage(ColorUtil.toComponent(text));
        } else {
            sender.sendMessage(ColorUtil.colorize(text));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();

            if (hasPermission(sender, "royautorestart.reload") && "reload".startsWith(prefix)) {
                results.add("reload");
            }
            if (hasPermission(sender, "royautorestart.start") && "start".startsWith(prefix)) {
                results.add("start");
            }
            if (hasPermission(sender, "royautorestart.cancel") && "cancel".startsWith(prefix)) {
                results.add("cancel");
            }
            if (hasPermission(sender, "royautorestart.infotime") && "infotime".startsWith(prefix)) {
                results.add("infotime");
            }
            if (hasPermission(sender, "royautorestart.version") && "version".startsWith(prefix)) {
                results.add("version");
            }
            if ("help".startsWith(prefix)) {
                results.add("help");
            }
            return results;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("start") && hasPermission(sender, "royautorestart.start")) {
            return Arrays.asList("30", "60", "120", "300");
        }

        return Collections.emptyList();
    }
}
