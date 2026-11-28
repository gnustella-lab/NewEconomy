/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class LinkDiscordCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;

    public LinkDiscordCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7c\u00a7l\u2717 \u00a7cOnly players can use this command!");
            return true;
        }
        if (!this.plugin.getDiscordIntegration().isEnabled()) {
            sender.sendMessage("\u00a7c\u00a7l\u2717 \u00a7cDiscord integration is not enabled!");
            return true;
        }
        Player player = (Player)sender;
        UUID playerUUID = player.getUniqueId();
        if (this.plugin.getDiscordAccountLinker().isLinked(playerUUID)) {
            sender.sendMessage("");
            sender.sendMessage("\u00a78\u00a7m                                                                  ");
            sender.sendMessage("");
            sender.sendMessage("  \u00a7e\u00a7l\u26a0 \u00a76\u00a7lACCOUNT ALREADY LINKED");
            sender.sendMessage("");
            sender.sendMessage("  \u00a7f\u2713 Your account is already linked to Discord!");
            sender.sendMessage("  \u00a7f\u2713 You can use economy commands directly from Discord.");
            sender.sendMessage("");
            sender.sendMessage("\u00a78\u00a7m                                                                  ");
            sender.sendMessage("");
            return true;
        }
        String linkCode = this.plugin.getDiscordAccountLinker().generateLinkCode(playerUUID);
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                                                  ");
        player.sendMessage("");
        player.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72\u00a7lDISCORD LINKING CODE");
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                                                  ");
        player.sendMessage("");
        player.sendMessage("  \u00a7f\u2713 Your linking code:");
        player.sendMessage("  \u00a7f\u2713 \u00a7e\u00a7l" + linkCode);
        player.sendMessage("");
        player.sendMessage("  \u00a7f\u2713 On Discord, use the command:");
        player.sendMessage("  \u00a7f\u2713 \u00a7e\u00a7l/vincular codigo:" + linkCode);
        player.sendMessage("");
        player.sendMessage("  \u00a7c\u00a7l\u26a0 \u00a7cThis code expires in 5 minutes!");
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                                                  ");
        player.sendMessage("");
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return new ArrayList<String>();
    }
}
