/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.discord;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.PlayerAccount;
import com.neweconomy.plugin.data.Transaction;
import com.neweconomy.plugin.discord.DiscordAccountLinker;
import com.neweconomy.plugin.discord.DiscordAutoLinker;
import com.neweconomy.plugin.discord.DiscordEmbedBuilder;
import com.neweconomy.plugin.discord.DiscordNotificationManager;
import java.awt.Color;
import java.util.ArrayList;
import java.util.UUID;
import java.util.logging.Logger;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;

public class DiscordCommandHandler
extends ListenerAdapter {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final DiscordAccountLinker accountLinker;
    private final DiscordNotificationManager notificationManager;
    private final DiscordAutoLinker autoLinker;

    public DiscordCommandHandler(NewEconomyPlugin plugin, DiscordAccountLinker accountLinker, DiscordNotificationManager notificationManager, DiscordAutoLinker autoLinker) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.accountLinker = accountLinker;
        this.notificationManager = notificationManager;
        this.autoLinker = autoLinker;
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
                break;
            }
            case "historico": {
                this.handleHistory(event);
                break;
            }
            case "top": {
                this.handleTop(event);
                break;
            }
            case "stats": {
                this.handleStats(event);
                break;
            }
            case "banco": {
                this.handleBank(event);
                break;
            }
            case "emprestimo": {
                this.handleLoan(event);
                break;
            }
            case "diario": {
                this.handleDaily(event);
                break;
            }
            case "conquistas": {
                this.handleAchievements(event);
                break;
            }
            case "solicitar": {
                this.handleRequest(event);
                break;
            }
            case "ecoadmin": {
                this.handleAdmin(event);
                break;
            }
            default: {
                event.reply("\u274c Command not recognized!").setEphemeral(true).queue();
            }
        }
    }

    private void handleBalance(SlashCommandInteractionEvent event) {
        UUID minecraftUUID = this.getLinkedUUID(event);
        if (minecraftUUID == null) {
            event.replyEmbeds(DiscordEmbedBuilder.error("Account Not Linked", "Your Discord account is not linked! Use `/vincular <code>` after generating the code in Minecraft with `/linkdiscord`"), new MessageEmbed[0]).setEphemeral(true).queue();
        } else {
            OfflinePlayer player = Bukkit.getOfflinePlayer((UUID)minecraftUUID);
            double balance = this.plugin.getEconomyManager().getBalance(player);
            PlayerAccount account = this.plugin.getEconomyManager().getAccount(player);
            String bankBalance = null;
            if (account != null && this.plugin.isFeatureEnabled("bank-system")) {
                bankBalance = this.plugin.getEconomyManager().formatBalance(account.getBankBalance());
            }
            MessageEmbed embed = DiscordEmbedBuilder.balance(player.getName(), this.plugin.getEconomyManager().formatBalance(balance), bankBalance);
            event.replyEmbeds(embed, new MessageEmbed[0]).setEphemeral(true).queue();
        }
    }

    private void handlePay(SlashCommandInteractionEvent event) {
        UUID senderUUID = this.getLinkedUUID(event);
        if (senderUUID == null) {
            event.replyEmbeds(DiscordEmbedBuilder.error("Account Not Linked", "You need to link your account first! Use `/linkdiscord` in Minecraft to generate a code."), new MessageEmbed[0]).setEphemeral(true).queue();
        } else {
            User targetDiscordUser = event.getOption("usuario").getAsUser();
            String targetDiscordID = targetDiscordUser.getId();
            String targetDiscordUsername = targetDiscordUser.getName();
            double amount = event.getOption("valor").getAsDouble();
            UUID targetUUID = this.accountLinker.getMinecraftUUID(targetDiscordID);
            if (targetUUID == null) {
                targetUUID = this.autoLinker.tryAutoLink(targetDiscordID, targetDiscordUsername);
                if (targetUUID == null) {
                    event.replyEmbeds(DiscordEmbedBuilder.error("Unlinked User", String.format("User **%s** does not have a linked Minecraft account!\n\n**To link:**\n1. The user must join the Minecraft server\n2. Use the command `/linkdiscord`\n3. Copy the generated code\n4. Use `/vincular codigo:CODIGO` here on Discord\n\n**Tip:** If the Minecraft name is the same as the Discord name, linking may happen automatically!", targetDiscordUsername)), new MessageEmbed[0]).setEphemeral(true).queue();
                    return;
                }
                this.logger.info(String.format("[AutoLink] Automatic linking completed for %s during payment", targetDiscordUsername));
            }
            double maxTransfer = this.plugin.getConfig().getDouble("discord.limits.max-transfer", 5000.0);
            double minTransfer = this.plugin.getConfig().getDouble("discord.limits.min-transfer", 1.0);
            if (!(amount < minTransfer) && !(amount > maxTransfer)) {
                OfflinePlayer sender = Bukkit.getOfflinePlayer((UUID)senderUUID);
                OfflinePlayer target = Bukkit.getOfflinePlayer((UUID)targetUUID);
                if (sender.getUniqueId().equals(target.getUniqueId())) {
                    event.replyEmbeds(DiscordEmbedBuilder.error("Error", "You cannot pay yourself!"), new MessageEmbed[0]).setEphemeral(true).queue();
                } else {
                    double fee = this.plugin.getEconomyManager().getTransactionFee(amount);
                    double totalRequired = amount + fee;
                    if (!this.plugin.getEconomyManager().hasBalance(sender, totalRequired)) {
                        event.replyEmbeds(DiscordEmbedBuilder.error("Insufficient Balance", String.format("You need %s (amount + fee) but only have %s", this.plugin.getEconomyManager().formatBalance(totalRequired), this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getBalance(sender)))), new MessageEmbed[0]).setEphemeral(true).queue();
                    } else {
                        event.deferReply().setEphemeral(false).queue();
                        Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> {
                            boolean success = this.plugin.getEconomyManager().transferBalance(sender, target, amount);
                            if (success) {
                                MessageEmbed embed = DiscordEmbedBuilder.transaction(sender.getName(), target.getName(), this.plugin.getEconomyManager().formatBalance(amount), this.plugin.getEconomyManager().formatBalance(fee), this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getBalance(sender)));
                                event.getHook().sendMessageEmbeds(embed, new MessageEmbed[0]).queue();
                                this.notificationManager.notifyTransactionReceived(target, sender, amount);
                                if (this.plugin.getConfig().getBoolean("discord.transactions.notify-ingame", true)) {
                                    this.notificationManager.notifyInGame(target.getUniqueId(), String.format("You received %s from %s via Discord!", this.plugin.getEconomyManager().formatBalance(amount), sender.getName()));
                                }
                                this.notificationManager.logTransaction(sender.getName(), target.getName(), amount, "Discord");
                                this.logger.info(String.format("[Discord] %s paid %s to %s", sender.getName(), this.plugin.getEconomyManager().formatBalance(amount), target.getName()));
                            } else {
                                event.getHook().sendMessageEmbeds(DiscordEmbedBuilder.error("Transaction Error", "Could not complete the transaction. Try again."), new MessageEmbed[0]).queue();
                            }
                        });
                    }
                }
            } else {
                event.replyEmbeds(DiscordEmbedBuilder.error("Invalid Amount", String.format("The value must be between %s and %s", this.plugin.getEconomyManager().formatBalance(minTransfer), this.plugin.getEconomyManager().formatBalance(maxTransfer))), new MessageEmbed[0]).setEphemeral(true).queue();
            }
        }
    }

    private void handleLink(SlashCommandInteractionEvent event) {
        String discordID = event.getUser().getId();
        String linkCode = event.getOption("codigo").getAsString();
        if (this.accountLinker.isDiscordLinked(discordID)) {
            event.replyEmbeds(DiscordEmbedBuilder.warning("Already Linked", "Your Discord account is already linked to a Minecraft account!"), new MessageEmbed[0]).setEphemeral(true).queue();
        } else {
            UUID minecraftUUID = this.accountLinker.consumeLinkCode(linkCode);
            if (minecraftUUID == null) {
                event.replyEmbeds(DiscordEmbedBuilder.error("Invalid or Expired Code", "The provided code is invalid or has already expired!\n\n**How to link:**\n1. In Minecraft, use `/linkdiscord`\n2. Copy the generated code (e.g.: ABC-123)\n3. Use `/vincular codigo:ABC-123` here on Discord\n\n**Note:** Codes expire in 5 minutes!"), new MessageEmbed[0]).setEphemeral(true).queue();
            } else {
                OfflinePlayer player = Bukkit.getOfflinePlayer((UUID)minecraftUUID);
                if (!player.hasPlayedBefore() && !player.isOnline()) {
                    event.replyEmbeds(DiscordEmbedBuilder.error("Player Not Found", "Could not find a player with this code!"), new MessageEmbed[0]).setEphemeral(true).queue();
                } else {
                    this.accountLinker.linkAccounts(minecraftUUID, discordID, player.getName());
                    event.replyEmbeds(DiscordEmbedBuilder.success("Account Linked!", String.format("\u2705 Your Discord account was successfully linked to the **%s** account!\n\n\ud83c\udfae You can now use all economy commands directly from Discord!\n\n**Available commands:**\n\u2022 `/balance` - View your balance\n\u2022 `/pay` - Send money\n\u2022 `/history` - View transactions\n\u2022 `/stats` - View statistics\n\u2022 And much more!", player.getName())), new MessageEmbed[0]).setEphemeral(true).queue();
                    this.notificationManager.notifyInGame(minecraftUUID, "\u00a7a\u2713 Your account was successfully linked to Discord!");
                }
            }
        }
    }

    private void handleHistory(SlashCommandInteractionEvent event) {
        UUID minecraftUUID = this.getLinkedUUID(event);
        if (minecraftUUID == null) {
            event.replyEmbeds(DiscordEmbedBuilder.error("Account Not Linked", "You need to link your account first!"), new MessageEmbed[0]).setEphemeral(true).queue();
        } else if (!this.plugin.isFeatureEnabled("transaction-history")) {
            event.replyEmbeds(DiscordEmbedBuilder.error("Feature Disabled", "Transaction history is disabled on the server!"), new MessageEmbed[0]).setEphemeral(true).queue();
        } else {
            OfflinePlayer player = Bukkit.getOfflinePlayer((UUID)minecraftUUID);
            ArrayList transactions = new ArrayList();
            if (transactions.isEmpty()) {
                event.replyEmbeds(DiscordEmbedBuilder.info("Empty History", "You do not have any recorded transactions yet!"), new MessageEmbed[0]).setEphemeral(true).queue();
            } else {
                EmbedBuilder builder = DiscordEmbedBuilder.historyBuilder(player.getName(), 1, 1);
                for (int i = 0; i < Math.min(10, transactions.size()); ++i) {
                    Transaction t = (Transaction)transactions.get(i);
                    String emoji = t.getFromPlayer() != null && t.getFromPlayer().equals(minecraftUUID) ? "\ud83d\udce4" : "\ud83d\udce5";
                    String otherParty = "System";
                    if (t.getFromPlayer() != null && !t.getFromPlayer().equals(minecraftUUID)) {
                        otherParty = Bukkit.getOfflinePlayer((UUID)t.getFromPlayer()).getName();
                    } else if (t.getToPlayer() != null && !t.getToPlayer().equals(minecraftUUID)) {
                        otherParty = Bukkit.getOfflinePlayer((UUID)t.getToPlayer()).getName();
                    }
                    builder.addField(emoji + " " + t.getType().name(), String.format("**%s** - %s\n%s", this.plugin.getEconomyManager().formatBalance(t.getAmount()), otherParty, t.getReason()), false);
                }
                event.replyEmbeds(builder.build(), new MessageEmbed[0]).setEphemeral(true).queue();
            }
        }
    }

    private void handleTop(SlashCommandInteractionEvent event) {
        event.replyEmbeds(DiscordEmbedBuilder.info("Under Development", "The ranking command is still under development!"), new MessageEmbed[0]).setEphemeral(true).queue();
    }

    private void handleStats(SlashCommandInteractionEvent event) {
        UUID minecraftUUID = this.getLinkedUUID(event);
        if (minecraftUUID == null) {
            event.replyEmbeds(DiscordEmbedBuilder.error("Account Not Linked", "You need to link your account first!"), new MessageEmbed[0]).setEphemeral(true).queue();
        } else {
            OfflinePlayer player = Bukkit.getOfflinePlayer((UUID)minecraftUUID);
            PlayerAccount account = this.plugin.getEconomyManager().getAccount(player);
            if (account == null) {
                event.replyEmbeds(DiscordEmbedBuilder.error("Account Not Found", "Could not find your account!"), new MessageEmbed[0]).setEphemeral(true).queue();
            } else {
                EmbedBuilder builder = DiscordEmbedBuilder.custom(new Color(52, 152, 219), "\ud83d\udcca Statistics for " + player.getName());
                builder.addField("Total Balance", this.plugin.getEconomyManager().formatBalance(account.getBalance()), true);
                builder.addField("Bank Balance", this.plugin.getEconomyManager().formatBalance(account.getBankBalance()), true);
                builder.addField("Account Created", "Ativa", true);
                event.replyEmbeds(builder.build(), new MessageEmbed[0]).setEphemeral(true).queue();
            }
        }
    }

    private void handleBank(SlashCommandInteractionEvent event) {
        event.replyEmbeds(DiscordEmbedBuilder.info("Under Development", "Banking commands via Discord are still under development!"), new MessageEmbed[0]).setEphemeral(true).queue();
    }

    private void handleLoan(SlashCommandInteractionEvent event) {
        event.replyEmbeds(DiscordEmbedBuilder.info("Under Development", "Loan commands via Discord are still under development!"), new MessageEmbed[0]).setEphemeral(true).queue();
    }

    private void handleDaily(SlashCommandInteractionEvent event) {
        event.replyEmbeds(DiscordEmbedBuilder.info("Under Development", "The daily reward command via Discord is still under development!"), new MessageEmbed[0]).setEphemeral(true).queue();
    }

    private void handleAchievements(SlashCommandInteractionEvent event) {
        event.replyEmbeds(DiscordEmbedBuilder.info("Under Development", "The achievements command via Discord is still under development!"), new MessageEmbed[0]).setEphemeral(true).queue();
    }

    private void handleRequest(SlashCommandInteractionEvent event) {
        event.replyEmbeds(DiscordEmbedBuilder.info("Under Development", "Payment request commands via Discord are still under development!"), new MessageEmbed[0]).setEphemeral(true).queue();
    }

    private void handleAdmin(SlashCommandInteractionEvent event) {
        event.replyEmbeds(DiscordEmbedBuilder.info("Under Development", "Administrative commands via Discord are still under development!"), new MessageEmbed[0]).setEphemeral(true).queue();
    }

    private UUID getLinkedUUID(SlashCommandInteractionEvent event) {
        String discordID = event.getUser().getId();
        return this.accountLinker.getMinecraftUUID(discordID);
    }
}
