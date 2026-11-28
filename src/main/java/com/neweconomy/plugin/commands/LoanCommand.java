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
import java.util.concurrent.TimeUnit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class LoanCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;
    private final EconomyManager economyManager;
    private final double maxLoanAmount;
    private final double interestRate;

    public LoanCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.economyManager = plugin.getEconomyManager();
        this.maxLoanAmount = plugin.getConfig().getDouble("loans.max-amount", 5000.0);
        this.interestRate = plugin.getConfig().getDouble("loans.interest-rate", 10.0);
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player)sender;
        PlayerAccount account = this.economyManager.getOrCreateAccount((OfflinePlayer)player);
        if (args.length == 0) {
            this.showLoanInfo(player, account);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "take": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u2716 Use: /loan take <amount>");
                    return true;
                }
                this.handleTakeLoan(player, account, args[1]);
                break;
            }
            case "pay": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u2716 Use: /loan pay <amount>");
                    return true;
                }
                this.handlePayLoan(player, account, args[1]);
                break;
            }
            case "info": {
                this.showLoanInfo(player, account);
                break;
            }
            default: {
                player.sendMessage("\u00a7c\u2716 Invalid subcommand!");
                player.sendMessage("\u00a7e\u26a1 Use: /loan [take|pay|info]");
            }
        }
        return true;
    }

    private void showLoanInfo(Player player, PlayerAccount account) {
        String symbol = this.economyManager.getCurrencySymbol();
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7c\u00a7l        \ud83d\udcb0 LOAN SYSTEM");
        player.sendMessage("");
        if (account.hasActiveLoan()) {
            long daysSinceLoan = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - account.getLoanTakenTime());
            player.sendMessage("  \u00a77Active loan: \u00a7c" + symbol + String.format("%.2f", account.getLoanAmount()));
            player.sendMessage("  \u00a77Current debt: \u00a7e" + symbol + String.format("%.2f", account.getLoanDebt()));
            player.sendMessage("  \u00a77Days since loan: \u00a7f" + daysSinceLoan);
            player.sendMessage("");
            player.sendMessage("  \u00a7e/loan pay <amount>");
        } else {
            player.sendMessage("  \u00a77You have no active loans");
            player.sendMessage("");
            player.sendMessage("  \u00a77Maximum amount: \u00a7a" + symbol + String.format("%.2f", this.maxLoanAmount));
            player.sendMessage("  \u00a77Interest rate: \u00a7c" + this.interestRate + "%");
            player.sendMessage("");
            player.sendMessage("  \u00a7e/loan take <amount>");
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void handleTakeLoan(Player player, PlayerAccount account, String amountStr) {
        if (account.hasActiveLoan()) {
            player.sendMessage("\u00a7c\u2716 You already have an active loan!");
            player.sendMessage("\u00a77Pay your current debt before taking another loan.");
        } else {
            try {
                double amount = Double.parseDouble(amountStr);
                if (amount <= 0.0) {
                    player.sendMessage("\u00a7c\u2716 The value must be greater than zero!");
                    return;
                }
                if (amount > this.maxLoanAmount) {
                    player.sendMessage("\u00a7c\u2716 The maximum loan value is " + this.economyManager.formatBalance(this.maxLoanAmount));
                    return;
                }
                double debt = amount * (1.0 + this.interestRate / 100.0);
                account.setLoanAmount(amount);
                account.setLoanDebt(debt);
                account.setLoanTakenTime(System.currentTimeMillis());
                account.addBalance(amount);
                this.economyManager.saveDataAsync();
                player.sendMessage("\u00a78\u00a7m                                           ");
                player.sendMessage("\u00a7a\u00a7l\u2713 LOAN APPROVED");
                player.sendMessage("");
                String var10001 = this.economyManager.formatBalance(amount);
                player.sendMessage("  \u00a77Loan amount: \u00a7a" + var10001);
                var10001 = this.economyManager.formatBalance(debt);
                player.sendMessage("  \u00a77Total to pay: \u00a7e" + var10001);
                player.sendMessage("  \u00a77Interest rate: \u00a7c" + this.interestRate + "%");
                player.sendMessage("");
                player.sendMessage("  \u00a77The money was added to your wallet");
                player.sendMessage("\u00a78\u00a7m                                           ");
                var10001 = this.economyManager.formatBalance(amount);
                player.sendActionBar("\u00a7a\u2713 Loan of " + var10001 + " approved!");
            }
            catch (NumberFormatException var8) {
                player.sendMessage("\u00a7c\u2716 Invalid value! Use numbers only.");
            }
        }
    }

    private void handlePayLoan(Player player, PlayerAccount account, String amountStr) {
        if (!account.hasActiveLoan()) {
            player.sendMessage("\u00a7c\u2716 You don't have any active loans!");
        } else {
            try {
                double amount;
                double d = amount = !amountStr.equalsIgnoreCase("tudo") && !amountStr.equalsIgnoreCase("all") ? Double.parseDouble(amountStr) : account.getLoanDebt();
                if (amount <= 0.0) {
                    player.sendMessage("\u00a7c\u2716 The value must be greater than zero!");
                    return;
                }
                if (!account.hasBalance(amount)) {
                    player.sendMessage("\u00a7c\u2716 You don't have enough balance!");
                    EconomyManager var10 = this.economyManager;
                    player.sendMessage("\u00a77Available balance: \u00a7e" + var10.formatBalance(account.getBalance()));
                    return;
                }
                double paidAmount = Math.min(amount, account.getLoanDebt());
                if (account.payLoan(paidAmount)) {
                    this.economyManager.saveDataAsync();
                    boolean loanPaidOff = account.getLoanDebt() <= 0.0;
                    player.sendMessage("\u00a78\u00a7m                                           ");
                    player.sendMessage("\u00a7a\u00a7l\u2713 PAYMENT COMPLETED");
                    player.sendMessage("");
                    String var10001 = this.economyManager.formatBalance(paidAmount);
                    player.sendMessage("  \u00a77Amount paid: \u00a7e" + var10001);
                    if (loanPaidOff) {
                        player.sendMessage("  \u00a7a\u00a7l\u2713 LOAN PAID OFF!");
                        player.sendMessage("");
                        player.sendMessage("  \u00a77Congratulations! You are debt-free!");
                    } else {
                        EconomyManager var10 = this.economyManager;
                        player.sendMessage("  \u00a77Remaining debt: \u00a7c" + var10.formatBalance(account.getLoanDebt()));
                    }
                    player.sendMessage("\u00a78\u00a7m                                           ");
                    if (loanPaidOff) {
                        player.sendActionBar("\u00a7a\u00a7l\u2713 LOAN PAID OFF!");
                    } else {
                        var10001 = this.economyManager.formatBalance(paidAmount);
                        player.sendActionBar("\u00a7a\u2713 Paid " + var10001);
                    }
                } else {
                    player.sendMessage("\u00a7c\u2716 Error making payment!");
                }
            }
            catch (NumberFormatException var9) {
                player.sendMessage("\u00a7c\u2716 Invalid value! Use numbers only or 'all'.");
            }
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            completions.addAll(Arrays.asList("take", "pay", "info"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("pay")) {
            completions.add("tudo");
        }
        return completions;
    }
}
