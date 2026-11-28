/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.discord;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.discord.DiscordAccountLinker;
import java.util.Iterator;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class DiscordAutoLinker {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final DiscordAccountLinker accountLinker;

    public DiscordAutoLinker(NewEconomyPlugin plugin, DiscordAccountLinker accountLinker) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.accountLinker = accountLinker;
    }

    public UUID tryAutoLink(String discordID, String discordUsername) {
        if (this.accountLinker.isDiscordLinked(discordID)) {
            return this.accountLinker.getMinecraftUUID(discordID);
        }
        Player onlinePlayer = this.findOnlinePlayer(discordUsername);
        if (onlinePlayer != null) {
            return this.attemptLink(discordID, discordUsername, onlinePlayer.getUniqueId(), onlinePlayer.getName());
        }
        OfflinePlayer offlinePlayer = this.findOfflinePlayer(discordUsername);
        return offlinePlayer != null ? this.attemptLink(discordID, discordUsername, offlinePlayer.getUniqueId(), offlinePlayer.getName()) : null;
    }

    private Player findOnlinePlayer(String discordUsername) {
        Player p;
        String cleanUsername = this.cleanUsername(discordUsername);
        Player player = Bukkit.getPlayer((String)cleanUsername);
        if (player != null && player.isOnline()) {
            return player;
        }
        Iterator var4 = Bukkit.getOnlinePlayers().iterator();
        do {
            if (var4.hasNext()) continue;
            return null;
        } while (!(p = (Player)var4.next()).getName().equalsIgnoreCase(cleanUsername));
        return p;
    }

    private OfflinePlayer findOfflinePlayer(String discordUsername) {
        String cleanUsername = this.cleanUsername(discordUsername);
        OfflinePlayer player = Bukkit.getOfflinePlayer((String)cleanUsername);
        if (player.hasPlayedBefore()) {
            return player;
        }
        for (OfflinePlayer p : Bukkit.getOfflinePlayers()) {
            if (p.getName() == null || !p.getName().equalsIgnoreCase(cleanUsername)) continue;
            return p;
        }
        return null;
    }

    private UUID attemptLink(String discordID, String discordUsername, UUID minecraftUUID, String minecraftName) {
        if (this.accountLinker.isLinked(minecraftUUID)) {
            String existingDiscordID = this.accountLinker.getDiscordID(minecraftUUID);
            if (!existingDiscordID.equals(discordID)) {
                this.logger.warning(String.format("[AutoLink] Link attempt for %s (Discord: %s) failed - already linked to another Discord account", minecraftName, discordUsername));
                return null;
            }
            return minecraftUUID;
        }
        if (!this.plugin.getConfig().getBoolean("discord.auto-link.enabled", true)) {
            return null;
        }
        boolean requireConfirmation = this.plugin.getConfig().getBoolean("discord.auto-link.require-confirmation", false);
        if (requireConfirmation) {
            this.logger.info(String.format("[AutoLink] Automatic linking requires confirmation: %s <-> %s (Discord: %s)", minecraftName, minecraftUUID, discordUsername));
            return null;
        }
        this.accountLinker.linkAccounts(minecraftUUID, discordID, minecraftName);
        this.logger.info(String.format("[AutoLink] \u2713 Automatic linking successful: %s (Minecraft) <-> %s (Discord)", minecraftName, discordUsername));
        Player player = Bukkit.getPlayer((UUID)minecraftUUID);
        if (player != null && player.isOnline()) {
            player.sendMessage("");
            player.sendMessage("\u00a78\u00a7m                                                                  ");
            player.sendMessage("");
            player.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72\u00a7lACCOUNT AUTOMATICALLY LINKED");
            player.sendMessage("");
            player.sendMessage("  \u00a7f\u2713 Your account was linked to Discord: \u00a7e" + discordUsername);
            player.sendMessage("  \u00a7f\u2713 Now you can use economy commands on Discord!");
            player.sendMessage("");
            player.sendMessage("\u00a78\u00a7m                                                                  ");
            player.sendMessage("");
        }
        return minecraftUUID;
    }

    private String cleanUsername(String username) {
        return username.replaceAll("[^a-zA-Z0-9_]", "").trim();
    }

    private boolean isSimilar(String name1, String name2) {
        String clean2;
        String clean1 = this.cleanUsername(name1).toLowerCase();
        if (clean1.equals(clean2 = this.cleanUsername(name2).toLowerCase())) {
            return true;
        }
        return clean1.contains(clean2) || clean2.contains(clean1);
    }
}
