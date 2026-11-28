/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class PayCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;

    public PayCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        double amount;
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cOnly players can use this command!");
            return true;
        }
        if (args.length != 2) {
            sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cCorrect usage: \u00a7e/pay <player> <amount>");
            return true;
        }
        Player player = (Player)sender;
        String targetName = args[0];
        String amountStr = args[1];
        OfflinePlayer target = Bukkit.getOfflinePlayer((String)targetName);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            player.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cPlayer \u00a7e" + targetName + " \u00a7chas never played on this server!");
            return true;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cYou cannot pay yourself!");
            return true;
        }
        try {
            amount = Double.parseDouble(amountStr);
        }
        catch (NumberFormatException var21) {
            player.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cInvalid value! Use numbers only.");
            return true;
        }
        if (amount <= 0.0) {
            player.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cThe value must be greater than zero!");
            return true;
        }
        double minTransfer = this.plugin.getConfig().getDouble("economy.min-transfer", 1.0);
        if (amount < minTransfer) {
            player.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cThe minimum transfer value is " + this.plugin.getEconomyManager().formatBalance(minTransfer) + "!");
            return true;
        }
        double maxTransfer = this.plugin.getConfig().getDouble("economy.max-transfer", 10000.0);
        if (amount > maxTransfer) {
            player.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cThe maximum transfer value is " + this.plugin.getEconomyManager().formatBalance(maxTransfer) + "!");
            return true;
        }
        double fee = this.plugin.getEconomyManager().getTransactionFee(amount);
        double totalRequired = amount + fee;
        if (!this.plugin.getEconomyManager().hasBalance((OfflinePlayer)player, totalRequired)) {
            double currentBalance = this.plugin.getEconomyManager().getBalance((OfflinePlayer)player);
            player.sendMessage("");
            player.sendMessage("  \u00a7c\u00a7l\u2716 INSUFFICIENT BALANCE");
            player.sendMessage("");
            player.sendMessage("  \u00a7f\u2503 \u00a77Your balance: \u00a7c" + this.plugin.getEconomyManager().formatBalance(currentBalance));
            player.sendMessage("  \u00a7f\u2503 \u00a77Required: \u00a7e" + this.plugin.getEconomyManager().formatBalance(totalRequired));
            if (fee > 0.0) {
                player.sendMessage("  \u00a7f\u2503 \u00a77Fee: \u00a7c" + this.plugin.getEconomyManager().formatBalance(fee));
            }
            player.sendMessage("");
            return true;
        }
        boolean success = this.plugin.getEconomyManager().transferBalance((OfflinePlayer)player, target, amount);
        if (success) {
            Player targetPlayer;
            player.sendMessage("");
            player.sendMessage("\u00a78\u00a7m                                                                  ");
            player.sendMessage("");
            player.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72\u00a7lPAYMENT COMPLETED SUCCESSFULLY");
            player.sendMessage("");
            player.sendMessage("\u00a78\u00a7m                                                                  ");
            player.sendMessage("");
            player.sendMessage("  \u00a7f\u2503 \u00a77Amount Sent");
            player.sendMessage("  \u00a7f\u2503 \u00a7a\u00a7l" + this.plugin.getEconomyManager().formatBalance(amount));
            player.sendMessage("");
            String displayTargetName = target.getName() != null ? target.getName() : targetName;
            player.sendMessage("  \u00a7f\u2503 \u00a77Recipient: \u00a7f" + displayTargetName);
            if (fee > 0.0) {
                player.sendMessage("  \u00a7f\u2503 \u00a77Fee: \u00a7c-" + this.plugin.getEconomyManager().formatBalance(fee));
            }
            String var10001 = this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getBalance((OfflinePlayer)player));
            player.sendMessage("  \u00a7f\u2503 \u00a77New Balance: \u00a7a" + var10001);
            player.sendMessage("");
            player.sendMessage("\u00a78\u00a7m                                                                  ");
            if (target.isOnline() && (targetPlayer = target.getPlayer()) != null) {
                targetPlayer.sendMessage("");
                targetPlayer.sendMessage("\u00a78\u00a7m                                                                  ");
                targetPlayer.sendMessage("");
                targetPlayer.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72\u00a7lPAYMENT RECEIVED");
                targetPlayer.sendMessage("");
                targetPlayer.sendMessage("\u00a78\u00a7m                                                                  ");
                targetPlayer.sendMessage("");
                targetPlayer.sendMessage("  \u00a7f\u2503 \u00a77Amount Received");
                targetPlayer.sendMessage("  \u00a7f\u2503 \u00a7a\u00a7l+" + this.plugin.getEconomyManager().formatBalance(amount));
                targetPlayer.sendMessage("");
                targetPlayer.sendMessage("  \u00a7f\u2503 \u00a77Sender: \u00a7f" + player.getName());
                var10001 = this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getBalance(target));
                targetPlayer.sendMessage("  \u00a7f\u2503 \u00a77New Balance: \u00a7a" + var10001);
                targetPlayer.sendMessage("");
                targetPlayer.sendMessage("\u00a78\u00a7m                                                                  ");
                var10001 = this.plugin.getEconomyManager().formatBalance(amount);
                targetPlayer.sendActionBar("\u00a7a\u00a7l+\u00a7a\u00a7l" + var10001 + " \u00a77from \u00a7f" + player.getName());
                targetPlayer.playSound(targetPlayer.getLocation(), "entity.experience_orb.pickup", 1.0f, 1.0f);
            }
            var10001 = this.plugin.getEconomyManager().formatBalance(amount + fee);
            player.sendActionBar("\u00a7c\u00a7l-\u00a7c\u00a7l" + var10001 + " \u00a77to \u00a7f" + displayTargetName);
            player.playSound(player.getLocation(), "entity.player.levelup", 0.5f, 1.0f);
        } else {
            player.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cError making payment! Try again.");
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions;
        block3: {
            block2: {
                completions = new ArrayList<String>();
                if (args.length == 1) break block2;
                if (args.length != 2) break block3;
                List<String> amounts = List.of("10", "50", "100", "500", "1000");
                for (String amount : amounts) {
                    if (!amount.startsWith(args[1])) continue;
                    completions.add(amount);
                }
                break block3;
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.equals((Object)sender) || !player.getName().toLowerCase().startsWith(args[0].toLowerCase())) continue;
                completions.add(player.getName());
            }
        }
        return completions;
    }
}
