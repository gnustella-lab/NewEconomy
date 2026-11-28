/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.PlayerAccount;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class BalanceCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;

    public BalanceCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("\u00a7c\u00a7l[!] \u00a7cOnly players can use this command without arguments!");
                return true;
            }
            Player player = (Player)sender;
            this.showBalance(sender, (OfflinePlayer)player);
            return true;
        }
        if (args.length == 1) {
            if (!sender.hasPermission("neweconomy.balance.others")) {
                sender.sendMessage("\u00a7c\u00a7l[!] \u00a7cYou don't have permission to view other players' balances!");
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer((String)args[0]);
            if (!target.hasPlayedBefore() && !target.isOnline()) {
                sender.sendMessage("\u00a7c\u00a7l[!] \u00a7cPlayer \u00a7e" + args[0] + " \u00a7chas never played on this server!");
                return true;
            }
            this.showBalance(sender, target);
            return true;
        }
        sender.sendMessage("\u00a7c\u00a7l[!] \u00a7cCorrect usage: \u00a7e/balance [player]");
        return true;
    }

    private void showBalance(CommandSender sender, OfflinePlayer target) {
        PlayerAccount account = this.plugin.getEconomyManager().getOrCreateAccount(target);
        double balance = account.getBalance();
        if (sender.equals((Object)target)) {
            sender.sendMessage("\u00a78\u00a7m                                                                  ");
            sender.sendMessage("");
            sender.sendMessage("  \u00a76\u00a7l\u26a1 \u00a7e\u00a7lYOUR BALANCE \u00a76\u00a7l\u26a1");
            sender.sendMessage("");
            sender.sendMessage("\u00a78\u00a7m                                                                  ");
            sender.sendMessage("");
            sender.sendMessage("  \u00a7f\u2503 \u00a77Current Balance");
            sender.sendMessage("  \u00a7f\u2503 \u00a7a\u00a7l" + this.plugin.getEconomyManager().formatBalance(balance));
            sender.sendMessage("");
            if (balance == 0.0) {
                sender.sendMessage("  \u00a7f\u2503 \u00a7c\u26a0 \u00a77You're out of money!");
                sender.sendMessage("  \u00a7f\u2503 \u00a77How about working or asking for help?");
            } else if (balance < 50.0) {
                sender.sendMessage("  \u00a7f\u2503 \u00a7e\u26a0 \u00a77Your balance is low.");
                sender.sendMessage("  \u00a7f\u2503 \u00a77Watch your spending!");
            } else if (balance >= 1000.0 && balance < 10000.0) {
                sender.sendMessage("  \u00a7f\u2503 \u00a7a\u2713 \u00a77You are financially healthy!");
                sender.sendMessage("  \u00a7f\u2503 \u00a77Keep it up!");
            } else if (balance >= 10000.0) {
                sender.sendMessage("  \u00a7f\u2503 \u00a76\u2605 \u00a77You're rich!");
                sender.sendMessage("  \u00a7f\u2503 \u00a77How about helping other players?");
            }
            sender.sendMessage("");
            sender.sendMessage("\u00a78\u00a7m                                                                  ");
            if (sender instanceof Player) {
                ((Player)sender).sendActionBar("\u00a7a\u00a7l" + this.plugin.getEconomyManager().formatBalance(balance));
            }
        } else {
            sender.sendMessage("\u00a78\u00a7m                                                                  ");
            sender.sendMessage("");
            String targetDisplayName = target.getName() != null ? target.getName() : "Desconhecido";
            String var10001 = targetDisplayName.toUpperCase();
            sender.sendMessage("  \u00a7b\u00a7l\u25c6 \u00a73\u00a7lBALANCE OF " + var10001 + " \u00a7b\u00a7l\u25c6");
            sender.sendMessage("");
            sender.sendMessage("\u00a78\u00a7m                                                                  ");
            sender.sendMessage("");
            var10001 = targetDisplayName;
            sender.sendMessage("  \u00a7f\u2503 \u00a77Player: \u00a7f" + var10001);
            var10001 = this.plugin.getEconomyManager().formatBalance(balance);
            sender.sendMessage("  \u00a7f\u2503 \u00a77Balance: \u00a7a\u00a7l" + var10001);
            sender.sendMessage("  \u00a7f\u2503 \u00a77Status: " + (target.isOnline() ? "\u00a7a\u25cf Online" : "\u00a78\u25cf Offline"));
            sender.sendMessage("");
            sender.sendMessage("\u00a78\u00a7m                                                                  ");
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1 && sender.hasPermission("neweconomy.balance.others")) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.getName().toLowerCase().startsWith(args[0].toLowerCase())) continue;
                completions.add(player.getName());
            }
        }
        return completions;
    }
}
