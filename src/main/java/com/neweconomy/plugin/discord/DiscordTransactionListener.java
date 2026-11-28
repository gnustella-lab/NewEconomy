/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.discord;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.discord.DiscordAccountLinker;
import java.util.UUID;
import java.util.logging.Logger;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

public class DiscordTransactionListener
extends ListenerAdapter {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final DiscordAccountLinker accountLinker;

    public DiscordTransactionListener(NewEconomyPlugin plugin, DiscordAccountLinker accountLinker) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.accountLinker = accountLinker;
    }

    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        switch (event.getName()) {
            case "saldo": {
                this.handleBalance(event);
                break;
            }
            case "pagar": {
                this.handlePay(event);
                break;
            }
            case "vincular": {
                this.handleLink(event);
            }
        }
    }

    private void handleBalance(SlashCommandInteractionEvent event) {
        String discordID = event.getUser().getId();
        UUID minecraftUUID = this.accountLinker.getMinecraftUUID(discordID);
        if (minecraftUUID == null) {
            event.reply("\u274c Your Discord account is not linked to any Minecraft account!").setEphemeral(true).queue();
        } else {
            OfflinePlayer player = Bukkit.getOfflinePlayer((UUID)minecraftUUID);
            double balance = this.plugin.getEconomyManager().getBalance(player);
            event.reply(String.format("\ud83d\udcb0 Your balance: **%s**", this.plugin.getEconomyManager().formatBalance(balance))).setEphemeral(true).queue();
        }
    }

    private void handlePay(SlashCommandInteractionEvent event) {
        String discordID = event.getUser().getId();
        UUID senderUUID = this.accountLinker.getMinecraftUUID(discordID);
        if (senderUUID == null) {
            event.reply("\u274c Your Discord account is not linked to any Minecraft account!").setEphemeral(true).queue();
        } else {
            String targetPlayerName = event.getOption("usuario").getAsString();
            double amount = event.getOption("valor").getAsDouble();
            if (amount <= 0.0) {
                event.reply("\u274c The value must be greater than zero!").setEphemeral(true).queue();
            } else {
                OfflinePlayer sender = Bukkit.getOfflinePlayer((UUID)senderUUID);
                OfflinePlayer target = Bukkit.getOfflinePlayer((String)targetPlayerName);
                if (!target.hasPlayedBefore() && !target.isOnline()) {
                    event.reply("\u274c Player not found!").setEphemeral(true).queue();
                } else {
                    double fee = this.plugin.getEconomyManager().getTransactionFee(amount);
                    double totalRequired = amount + fee;
                    if (!this.plugin.getEconomyManager().hasBalance(sender, totalRequired)) {
                        event.reply(String.format("\u274c Insufficient balance! You have %s but need %s", this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getBalance(sender)), this.plugin.getEconomyManager().formatBalance(totalRequired))).setEphemeral(true).queue();
                    } else {
                        boolean success = this.plugin.getEconomyManager().transferBalance(sender, target, amount);
                        if (success) {
                            String responseMessage = String.format("\u2705 Payment completed successfully!\n**Amount:** %s\n**Recipient:** %s\n**Fee:** %s\n**New balance:** %s", this.plugin.getEconomyManager().formatBalance(amount), target.getName(), this.plugin.getEconomyManager().formatBalance(fee), this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getBalance(sender)));
                            event.reply(responseMessage).setEphemeral(false).queue();
                            this.logger.info(String.format("[NewEconomy Discord] %s (Discord: %s) paid %s%.2f to %s", sender.getName(), discordID, this.plugin.getEconomyManager().getCurrencySymbol(), amount, target.getName()));
                        } else {
                            event.reply("\u274c Error completing the transaction!").setEphemeral(true).queue();
                        }
                    }
                }
            }
        }
    }

    private void handleLink(SlashCommandInteractionEvent event) {
        String discordID = event.getUser().getId();
        String linkCode = event.getOption("codigo").getAsString();
        if (!this.isValidLinkCode(linkCode)) {
            event.reply("\u274c Invalid linking code!").setEphemeral(true).queue();
        } else {
            UUID minecraftUUID = this.extractUUIDFromCode(linkCode);
            if (minecraftUUID == null) {
                event.reply("\u274c Error processing the code!").setEphemeral(true).queue();
            } else {
                OfflinePlayer player = Bukkit.getOfflinePlayer((UUID)minecraftUUID);
                this.accountLinker.linkAccounts(minecraftUUID, discordID, player.getName());
                event.reply(String.format("\u2705 Account linked successfully! Welcome, %s!", player.getName())).setEphemeral(true).queue();
            }
        }
    }

    private boolean isValidLinkCode(String code) {
        return code != null && code.length() == 36 && code.contains("-");
    }

    private UUID extractUUIDFromCode(String code) {
        try {
            return UUID.fromString(code);
        }
        catch (IllegalArgumentException var3) {
            return null;
        }
    }
}
