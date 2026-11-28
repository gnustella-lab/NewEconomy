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
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;

public class EconomyCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;

    public EconomyCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 0 && !args[0].equalsIgnoreCase("help") && !args[0].equalsIgnoreCase("help")) {
            switch (args[0].toLowerCase()) {
                case "info": {
                    this.sendInfoMessage(sender);
                    break;
                }
                case "top": 
                case "ranking": {
                    this.sendTopMessage(sender);
                    break;
                }
                case "stats": {
                    this.sendStatsMessage(sender);
                    break;
                }
                default: {
                    this.sendHelpMessage(sender);
                }
            }
            return true;
        }
        this.sendHelpMessage(sender);
        return true;
    }

    private void sendHelpMessage(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a76\u00a7l\u26a1 \u00a7e\u00a7lNEW ECONOMY \u00a76\u00a7l\u26a1");
        sender.sendMessage("  \u00a77Advanced Economy System");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7e\u00a7l\u25b8 \u00a7fAvailable Commands");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7a/balance \u00a78[\u00a77player\u00a78]");
        sender.sendMessage("    \u00a78\u2192 \u00a77View current balance");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7a/pay \u00a78<\u00a77player\u00a78> <\u00a77amount\u00a78>");
        sender.sendMessage("    \u00a78\u2192 \u00a77Send money");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7a/history");
        sender.sendMessage("    \u00a78\u2192 \u00a77View transaction history");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7a/economy \u00a78<\u00a77info\u00a78|\u00a77top\u00a78|\u00a77stats\u00a78>");
        sender.sendMessage("    \u00a78\u2192 \u00a77System information");
        sender.sendMessage("");
        if (sender.hasPermission("neweconomy.admin")) {
            sender.sendMessage("  \u00a7c\u00a7l\u25b8 \u00a7fAdmin Commands");
            sender.sendMessage("");
            sender.sendMessage("  \u00a7c/economyadmin give \u00a78<\u00a77player\u00a78> <\u00a77amount\u00a78>");
            sender.sendMessage("  \u00a7c/economyadmin remove \u00a78<\u00a77player\u00a78> <\u00a77amount\u00a78>");
            sender.sendMessage("  \u00a7c/economyadmin set \u00a78<\u00a77player\u00a78> <\u00a77amount\u00a78>");
            sender.sendMessage("  \u00a7c/economyadmin reset \u00a78<\u00a77player\u00a78>");
            sender.sendMessage("  \u00a7c/economyadmin reload");
            sender.sendMessage("");
        }
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
    }

    private void sendInfoMessage(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7b\u00a7l\u25c6 \u00a73\u00a7lSYSTEM INFORMATION \u00a7b\u00a7l\u25c6");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7f\u2503 \u00a77Currency: \u00a7b" + this.plugin.getEconomyManager().getCurrencyName());
        sender.sendMessage("  \u00a7f\u2503 \u00a77Symbol: \u00a7b" + this.plugin.getEconomyManager().getCurrencySymbol());
        EconomyManager var10001 = this.plugin.getEconomyManager();
        FileConfiguration var10002 = this.plugin.getConfig();
        sender.sendMessage("  \u00a7f\u2503 \u00a77Starting Balance: \u00a7a" + var10001.formatBalance(var10002.getDouble("economy.starting-balance", 100.0)));
        sender.sendMessage("  \u00a7f\u2503 \u00a77Compatibility: \u00a7aVault API");
        sender.sendMessage("  \u00a7f\u2503 \u00a77Version: \u00a7e5.1.0");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
    }

    private void sendTopMessage(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a76\u00a7l\u2605 \u00a7e\u00a7lWEALTH RANKING \u00a76\u00a7l\u2605");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        List<PlayerAccount> topAccounts = this.plugin.getEconomyManager().getTopAccounts(10);
        if (topAccounts.isEmpty()) {
            sender.sendMessage("  \u00a77No players in the ranking yet.");
        } else {
            for (int i = 0; i < topAccounts.size(); ++i) {
                PlayerAccount account = topAccounts.get(i);
                Object medal = "";
                String color = "\u00a7f";
                if (i == 0) {
                    medal = "\u00a76\u00a7l\u269c ";
                    color = "\u00a76";
                } else if (i == 1) {
                    medal = "\u00a77\u00a7l\u269c ";
                    color = "\u00a77";
                } else if (i == 2) {
                    medal = "\u00a7c\u00a7l\u269c ";
                    color = "\u00a7c";
                } else {
                    medal = "\u00a78" + (i + 1) + ". ";
                }
                sender.sendMessage("  " + (String)medal + color + account.getPlayerName() + " \u00a78\u2192 \u00a7a" + this.plugin.getEconomyManager().formatBalance(account.getBalance()));
            }
        }
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
    }

    private void sendStatsMessage(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7d\u00a7l\u25c8 \u00a75\u00a7lSERVER STATISTICS \u00a7d\u00a7l\u25c8");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7f\u2503 \u00a77Total Accounts: \u00a7e" + this.plugin.getEconomyManager().getTotalAccounts());
        sender.sendMessage("  \u00a7f\u2503 \u00a77Money in Circulation: \u00a7a" + this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getTotalMoney()));
        String var10001 = this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getTotalMoney() / (double)Math.max(1, this.plugin.getEconomyManager().getTotalAccounts()));
        sender.sendMessage("  \u00a7f\u2503 \u00a77Average per Player: \u00a7b" + var10001);
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            List<String> subcommands = Arrays.asList("help", "info", "top", "stats", "history");
            for (String sub : subcommands) {
                if (!sub.toLowerCase().startsWith(args[0].toLowerCase())) continue;
                completions.add(sub);
            }
        }
        return completions;
    }
}
