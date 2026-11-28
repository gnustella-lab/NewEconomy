/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.PlayerAccount;
import com.neweconomy.plugin.economy.EconomyManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class BankCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;
    private final EconomyManager economyManager;

    public BankCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.economyManager = plugin.getEconomyManager();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player)sender;
        PlayerAccount account = this.economyManager.getOrCreateAccount((OfflinePlayer)player);
        if (args.length == 0) {
            this.showBankInfo(player, account);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "deposit": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u2716 Use: /bank deposit <amount>");
                    return true;
                }
                this.handleDeposit(player, account, args[1]);
                break;
            }
            case "withdraw": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u2716 Use: /bank withdraw <amount>");
                    return true;
                }
                this.handleWithdraw(player, account, args[1]);
                break;
            }
            case "info": {
                this.showBankInfo(player, account);
                break;
            }
            default: {
                player.sendMessage("\u00a7c\u2716 Invalid subcommand!");
                player.sendMessage("\u00a7e\u26a1 Use: /bank [deposit|withdraw|info]");
            }
        }
        return true;
    }

    private void showBankInfo(Player player, PlayerAccount account) {
        String symbol = this.economyManager.getCurrencySymbol();
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a76\u00a7l           \u26a1 CENTRAL BANK \u26a1");
        player.sendMessage("");
        player.sendMessage("  \u00a77Wallet: \u00a7a" + symbol + String.format("%.2f", account.getBalance()));
        player.sendMessage("  \u00a77Bank: \u00a7e" + symbol + String.format("%.2f", account.getBankBalance()));
        player.sendMessage("  \u00a77Total: \u00a76" + symbol + String.format("%.2f", account.getTotalWealth()));
        player.sendMessage("");
        player.sendMessage("  \u00a77Interest: \u00a7a+0.5% \u00a77per day");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/bank deposit <amount>");
        player.sendMessage("  \u00a7e/bank withdraw <amount>");
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void handleDeposit(Player player, PlayerAccount account, String amountStr) {
        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0.0) {
                player.sendMessage("\u00a7c\u2716 The value must be greater than zero!");
                return;
            }
            if (!account.hasBalance(amount)) {
                player.sendMessage("\u00a7c\u2716 You don't have enough balance!");
                EconomyManager var7 = this.economyManager;
                player.sendMessage("\u00a77Available balance: \u00a7e" + var7.formatBalance(account.getBalance()));
                return;
            }
            if (account.depositToBank(amount)) {
                this.economyManager.saveDataAsync();
                player.sendMessage("\u00a78\u00a7m                                           ");
                player.sendMessage("\u00a7a\u00a7l\u2713 DEPOSIT COMPLETED");
                player.sendMessage("");
                String var10001 = this.economyManager.formatBalance(amount);
                player.sendMessage("  \u00a77Deposited value: \u00a7e" + var10001);
                EconomyManager var7 = this.economyManager;
                player.sendMessage("  \u00a77New bank balance: \u00a7a" + var7.formatBalance(account.getBankBalance()));
                player.sendMessage("\u00a78\u00a7m                                           ");
                var10001 = this.economyManager.formatBalance(amount);
                player.sendActionBar("\u00a7a\u2713 Deposited " + var10001);
            } else {
                player.sendMessage("\u00a7c\u2716 Error making deposit!");
            }
        }
        catch (NumberFormatException var6) {
            player.sendMessage("\u00a7c\u2716 Invalid value! Use numbers only.");
        }
    }

    private void handleWithdraw(Player player, PlayerAccount account, String amountStr) {
        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0.0) {
                player.sendMessage("\u00a7c\u2716 The value must be greater than zero!");
                return;
            }
            if (amount > account.getBankBalance()) {
                player.sendMessage("\u00a7c\u2716 You don't have enough balance in the bank!");
                EconomyManager var7 = this.economyManager;
                player.sendMessage("\u00a77Bank balance: \u00a7e" + var7.formatBalance(account.getBankBalance()));
                return;
            }
            if (account.withdrawFromBank(amount)) {
                this.economyManager.saveDataAsync();
                player.sendMessage("\u00a78\u00a7m                                           ");
                player.sendMessage("\u00a7a\u00a7l\u2713 WITHDRAWAL COMPLETED");
                player.sendMessage("");
                String var10001 = this.economyManager.formatBalance(amount);
                player.sendMessage("  \u00a77Amount withdrawn: \u00a7e" + var10001);
                EconomyManager var7 = this.economyManager;
                player.sendMessage("  \u00a77New balance: \u00a7a" + var7.formatBalance(account.getBalance()));
                player.sendMessage("\u00a78\u00a7m                                           ");
                var10001 = this.economyManager.formatBalance(amount);
                player.sendActionBar("\u00a7a\u2713 Withdrawn " + var10001);
            } else {
                player.sendMessage("\u00a7c\u2716 Error making withdrawal!");
            }
        }
        catch (NumberFormatException var6) {
            player.sendMessage("\u00a7c\u2716 Invalid value! Use numbers only.");
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            completions.addAll(Arrays.asList("deposit", "withdraw", "info"));
        }
        return completions;
    }
}
