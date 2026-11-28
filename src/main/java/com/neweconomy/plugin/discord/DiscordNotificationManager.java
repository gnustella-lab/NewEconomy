/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.discord;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.Achievement;
import com.neweconomy.plugin.discord.DiscordAccountLinker;
import com.neweconomy.plugin.discord.DiscordEmbedBuilder;
import java.util.UUID;
import java.util.logging.Logger;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class DiscordNotificationManager {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final DiscordAccountLinker accountLinker;
    private JDA jda;

    public DiscordNotificationManager(NewEconomyPlugin plugin, DiscordAccountLinker accountLinker) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.accountLinker = accountLinker;
    }

    public void setJDA(JDA jda) {
        this.jda = jda;
    }

    public void sendDirectMessage(UUID minecraftUUID, String message) {
        String discordID;
        if (this.isEnabled() && this.jda != null && (discordID = this.accountLinker.getDiscordID(minecraftUUID)) != null) {
            try {
                User user = (User)this.jda.retrieveUserById(discordID).complete();
                if (user != null) {
                    user.openPrivateChannel().queue(channel -> channel.sendMessage((CharSequence)message).queue());
                }
            }
            catch (Exception var5) {
                this.logger.warning("[NewEconomy] Error sending Discord DM: " + var5.getMessage());
            }
        }
    }

    public void sendDirectMessageEmbed(UUID minecraftUUID, MessageEmbed embed) {
        String discordID;
        if (this.isEnabled() && this.jda != null && (discordID = this.accountLinker.getDiscordID(minecraftUUID)) != null) {
            try {
                User user = (User)this.jda.retrieveUserById(discordID).complete();
                if (user != null) {
                    user.openPrivateChannel().queue(channel -> channel.sendMessageEmbeds(embed, new MessageEmbed[0]).queue());
                }
            }
            catch (Exception var5) {
                this.logger.warning("[NewEconomy] Error sending Discord DM: " + var5.getMessage());
            }
        }
    }

    public void sendToLogChannel(MessageEmbed embed) {
        long channelId;
        if (this.isEnabled() && this.jda != null && (channelId = this.plugin.getConfig().getLong("discord.channels.logs", 0L)) != 0L) {
            try {
                TextChannel channel = this.jda.getTextChannelById(channelId);
                if (channel != null) {
                    channel.sendMessageEmbeds(embed, new MessageEmbed[0]).queue();
                }
            }
            catch (Exception var5) {
                this.logger.warning("[NewEconomy] Error sending message in logs channel: " + var5.getMessage());
            }
        }
    }

    public void sendToAnnouncementChannel(MessageEmbed embed) {
        long channelId;
        if (this.isEnabled() && this.jda != null && (channelId = this.plugin.getConfig().getLong("discord.channels.announcements", 0L)) != 0L) {
            try {
                TextChannel channel = this.jda.getTextChannelById(channelId);
                if (channel != null) {
                    channel.sendMessageEmbeds(embed, new MessageEmbed[0]).queue();
                }
            }
            catch (Exception var5) {
                this.logger.warning("[NewEconomy] Error sending message in announcements channel: " + var5.getMessage());
            }
        }
    }

    public void notifyTransactionReceived(OfflinePlayer receiver, OfflinePlayer sender, double amount) {
        if (this.plugin.getConfig().getBoolean("discord.notifications.dm-on-receive", true)) {
            String formattedAmount = this.plugin.getEconomyManager().formatBalance(amount);
            MessageEmbed embed = DiscordEmbedBuilder.success("Payment Received", String.format("You received **%s** from **%s**!", formattedAmount, sender.getName()));
            this.sendDirectMessageEmbed(receiver.getUniqueId(), embed);
        }
    }

    public void notifyPaymentRequest(OfflinePlayer receiver, OfflinePlayer sender, double amount, String reason, String requestId) {
        if (this.plugin.getConfig().getBoolean("discord.notifications.dm-on-request", true)) {
            String formattedAmount = this.plugin.getEconomyManager().formatBalance(amount);
            MessageEmbed embed = DiscordEmbedBuilder.paymentRequest(sender.getName(), receiver.getName(), formattedAmount, reason, requestId);
            this.sendDirectMessageEmbed(receiver.getUniqueId(), embed);
        }
    }

    public void notifyAchievement(Player player, Achievement achievement) {
        if (this.plugin.getConfig().getBoolean("discord.notifications.dm-on-achievement", true)) {
            MessageEmbed embed = DiscordEmbedBuilder.achievement(achievement.getName(), achievement.getDescription(), this.plugin.getEconomyManager().formatBalance(achievement.getReward()));
            this.sendDirectMessageEmbed(player.getUniqueId(), embed);
            if (this.plugin.getConfig().getBoolean("discord.notifications.channel-announce-achievements", false)) {
                this.sendToAnnouncementChannel(embed);
            }
        }
    }

    public void notifyDailyRewardReady(UUID minecraftUUID, String playerName) {
        if (this.plugin.getConfig().getBoolean("discord.notifications.dm-on-daily-ready", false)) {
            MessageEmbed embed = DiscordEmbedBuilder.info("Daily Reward Available", String.format("Hello **%s**! Your daily reward is available. Use `/diario` to collect it!", playerName));
            this.sendDirectMessageEmbed(minecraftUUID, embed);
        }
    }

    public void logTransaction(String sender, String receiver, double amount, String source) {
        if (this.plugin.getConfig().getBoolean("discord.logs.log-all-transactions", true)) {
            String formattedAmount = this.plugin.getEconomyManager().formatBalance(amount);
            MessageEmbed embed = DiscordEmbedBuilder.transaction(sender, receiver, formattedAmount, this.plugin.getEconomyManager().formatBalance(0.0), "N/A");
            this.sendToLogChannel(embed);
        }
    }

    public void notifyInGame(UUID minecraftUUID, String message) {
        Player player = this.plugin.getServer().getPlayer(minecraftUUID);
        if (player != null && player.isOnline()) {
            player.sendMessage("\u00a78[\u00a79Discord\u00a78] \u00a7f" + message);
        }
    }

    private boolean isEnabled() {
        return this.plugin.getConfig().getBoolean("discord.enabled", false);
    }
}
