/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.Transaction;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class HistoryCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm");

    public HistoryCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player)sender;
        List<Transaction> transactions = this.plugin.getEconomyManager().getPlayerTransactions(player.getUniqueId(), 10);
        if (transactions.isEmpty()) {
            sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cYou do not have any transaction history yet!");
            return true;
        }
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7e\u00a7l\u27d0 \u00a76\u00a7lTRANSACTION HISTORY \u00a7e\u00a7l\u27d0");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        for (Transaction transaction : transactions) {
            OfflinePlayer toPlayer;
            String date = this.dateFormat.format(new Date(transaction.getTimestamp()));
            String type = this.getTransactionTypeDisplay(transaction.getType());
            String amount = this.plugin.getEconomyManager().formatBalance(transaction.getAmount());
            String fromName = "SYSTEM";
            String toName = "SYSTEM";
            if (transaction.getFromPlayer() != null) {
                toPlayer = Bukkit.getOfflinePlayer((UUID)transaction.getFromPlayer());
                fromName = toPlayer.getName();
            }
            if (transaction.getToPlayer() != null) {
                toPlayer = Bukkit.getOfflinePlayer((UUID)transaction.getToPlayer());
                toName = toPlayer.getName();
            }
            if (player.getUniqueId().equals(transaction.getFromPlayer())) {
                sender.sendMessage("  \u00a7c\u00a7l\u2193 \u00a7f" + date);
                sender.sendMessage("    \u00a78\u2192 \u00a7c-" + amount + " \u00a77to \u00a7f" + toName);
                sender.sendMessage("    \u00a78\u2192 \u00a77" + type);
                sender.sendMessage("");
                continue;
            }
            if (!player.getUniqueId().equals(transaction.getToPlayer())) continue;
            sender.sendMessage("  \u00a7a\u00a7l\u2191 \u00a7f" + date);
            sender.sendMessage("    \u00a78\u2192 \u00a7a+" + amount + " \u00a77from \u00a7f" + fromName);
            sender.sendMessage("    \u00a78\u2192 \u00a77" + type);
            sender.sendMessage("");
        }
        sender.sendMessage("  \u00a77\u00a7oShowing the last 10 transactions");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        return true;
    }

    private String getTransactionTypeDisplay(Transaction.TransactionType type) {
        switch (type) {
            case TRANSFER: {
                return "Transfer";
            }
            case ADMIN_ADD: {
                return "Added by admin";
            }
            case ADMIN_REMOVE: {
                return "Removed by admin";
            }
            case ADMIN_SET: {
                return "Balance set by admin";
            }
            case FEE: {
                return "Transaction fee";
            }
            case INTEREST: {
                return "Interest received";
            }
        }
        return "Transaction";
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return new ArrayList<String>();
    }
}
