package com.kill3rbyte.onDutyPlugin;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import net.kyori.adventure.text.Component;
import org.bukkit.util.StringUtil;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class OnDutyCommand implements CommandExecutor, TabCompleter {

    private final OnDutyPlugin plugin;

    public OnDutyCommand(OnDutyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        final List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            List<String> subCommands = new ArrayList<>(List.of("on", "off"));
            if (sender.hasPermission("duty.reload")) {
                subCommands.add("reload");
            }
            StringUtil.copyPartialMatches(args[0], subCommands, completions);
        } else if (args.length == 2) {
            if ((args[0].equalsIgnoreCase("on") || args[0].equalsIgnoreCase("off")) && sender.hasPermission("duty.other")) {
                List<String> playerNames = Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .collect(Collectors.toList());
                StringUtil.copyPartialMatches(args[1], playerNames, completions);
            }
        }
        return completions;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        // --- HELP COMMAND HANDLING ---
        if (args.length == 0) {
            // Get the list of strings from messages.yml
            List<String> helpLines = plugin.getMessagesConfig().getStringList("cmd-usage");
            // Loop through and send each line
            for (String line : helpLines) {
                Component formattedLine = LegacyComponentSerializer.legacyAmpersand().deserialize(line);
                sender.sendMessage(formattedLine);
            }
            return true;
        }

        boolean shouldBroadcast = plugin.getConfig().getBoolean("broadcast", true);

        // --- RELOAD COMMAND HANDLING ---
        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("duty.reload")) {
                sendFormattedMessage(sender, "no-permission");
                return true;
            }
            plugin.reload();
            sendFormattedMessage(sender, "reload-success");
            if (sender instanceof Player) {
                sendFormattedMessage(Bukkit.getConsoleSender(), "reload-success");
            }
            return true;
        }

        // --- ON/OFF COMMAND HANDLING ---
        if (args.length == 1) { // Self
            if (!(sender instanceof Player self)) {
                sendFormattedMessage(sender, "must-be-player");
                return true;
            }
            if (args[0].equalsIgnoreCase("on")) {
                if (plugin.isPlayerOnDuty(self.getUniqueId())) {
                    sendFormattedMessage(self, "already-on-duty");
                } else {
                    plugin.setPlayerOnDuty(self.getUniqueId());
                    plugin.modifyGroup(self, "add");
                    sendFormattedMessage(self, "on-duty-success");
                    if (shouldBroadcast) {
                        sendFormattedMessage(null, "broadcast-on-duty", "%player%", self.getName());
                    }
                }
            } else if (args[0].equalsIgnoreCase("off")) {
                if (!plugin.isPlayerOnDuty(self.getUniqueId())) {
                    sendFormattedMessage(self, "already-off-duty");
                } else {
                    plugin.removePlayerFromDuty(self.getUniqueId());
                    plugin.modifyGroup(self, "remove");
                    sendFormattedMessage(self, "off-duty-success");
                    if (shouldBroadcast) {
                        sendFormattedMessage(null, "broadcast-off-duty", "%player%", self.getName());
                    }
                }
            } else {
                sendFormattedMessage(sender, "wrong-usage");
            }
            return true;
        }

        if (args.length == 2) { // Other
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sendFormattedMessage(sender, "player-not-online", "%player%", args[1]);
                return true;
            }
            if (args[0].equalsIgnoreCase("on")) {
                if (plugin.isPlayerOnDuty(target.getUniqueId())) {
                    sendFormattedMessage(sender, "other-already-on-duty", "%player%", target.getName());
                } else {
                    plugin.setPlayerOnDuty(target.getUniqueId());
                    plugin.modifyGroup(target, "add");
                    sendFormattedMessage(sender, "other-on-duty-success", "%player%", target.getName());
                    sendFormattedMessage(target, "notify-on-duty", "%player%", sender.getName());
                    if (shouldBroadcast) {
                        sendFormattedMessage(null, "broadcast-on-duty", "%player%", target.getName());
                    }
                }
            } else if (args[0].equalsIgnoreCase("off")) {
                if (!plugin.isPlayerOnDuty(target.getUniqueId())) {
                    sendFormattedMessage(sender, "other-already-off-duty", "%player%", target.getName());
                } else {
                    plugin.removePlayerFromDuty(target.getUniqueId());
                    plugin.modifyGroup(target, "remove");
                    sendFormattedMessage(sender, "other-off-duty-success", "%player%", target.getName());
                    sendFormattedMessage(target, "notify-off-duty", "%player%", sender.getName());
                    if (shouldBroadcast) {
                        sendFormattedMessage(null, "broadcast-off-duty", "%player%", target.getName());
                    }
                }
            } else {
                sendFormattedMessage(sender, "wrong-usage");
            }
            return true;
        }

        sendFormattedMessage(sender, "wrong-usage");
        return false;
    }

    private void sendFormattedMessage(CommandSender recipient, String messageKey, String... replacements) {
        String messageStr = plugin.getMessagesConfig().getString(messageKey, "&cMissing message: " + messageKey);
        if (replacements.length > 0) {
            for (int i = 0; i < replacements.length; i += 2) {
                if (i + 1 < replacements.length) {
                    messageStr = messageStr.replace(replacements[i], replacements[i + 1]);
                }
            }
        }
        String prefixStr = plugin.getConfig().getString("prefix", "&b[Duty] &r");
        Component prefixComponent = LegacyComponentSerializer.legacyAmpersand().deserialize(prefixStr);
        Component messageComponent = LegacyComponentSerializer.legacyAmpersand().deserialize(messageStr);
        Component finalMessage = prefixComponent.append(messageComponent);
        if (recipient == null) {
            Bukkit.broadcast(finalMessage);
        } else {
            recipient.sendMessage(finalMessage);
        }
    }
}
