/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class AdminEconomyCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;

    public AdminEconomyCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("neweconomy.admin")) {
            sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cYou don't have permission to use this command!");
            return true;
        }
        if (args.length == 0) {
            this.sendAdminHelp(sender);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "give": {
                this.handleGiveCommand(sender, args);
                break;
            }
            case "remove": 
            case "take": {
                this.handleTakeCommand(sender, args);
                break;
            }
            case "set": {
                this.handleSetCommand(sender, args);
                break;
            }
            case "reload": 
            case "recarregar": {
                this.handleReloadCommand(sender);
                break;
            }
            case "reset": 
            case "resetar": {
                this.handleResetCommand(sender, args);
                break;
            }
            default: {
                this.sendAdminHelp(sender);
            }
        }
        return true;
    }

    private void sendAdminHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7c\u00a7l\u2694 \u00a74\u00a7lADMINISTRATIVE COMMANDS \u00a7c\u00a7l\u2694");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7c/economyadmin give \u00a78<\u00a77player\u00a78> <\u00a77amount\u00a78>");
        sender.sendMessage("    \u00a78\u2192 \u00a77Add money to the account");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7c/economyadmin remove \u00a78<\u00a77player\u00a78> <\u00a77amount\u00a78>");
        sender.sendMessage("    \u00a78\u2192 \u00a77Remove money from the account");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7c/economyadmin set \u00a78<\u00a77player\u00a78> <\u00a77amount\u00a78>");
        sender.sendMessage("    \u00a78\u2192 \u00a77Set a specific balance");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7c/economyadmin reset \u00a78<\u00a77player\u00a78>");
        sender.sendMessage("    \u00a78\u2192 \u00a77Reset the account to its starting balance");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7c/economyadmin reload");
        sender.sendMessage("    \u00a78\u2192 \u00a77Reload settings");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                                                  ");
        sender.sendMessage("");
    }

    private void handleGiveCommand(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cCorrect usage: \u00a7e/ecoadmin give <player> <amount>");
        } else {
            OfflinePlayer target = Bukkit.getOfflinePlayer((String)args[1]);
            if (!target.hasPlayedBefore() && !target.isOnline()) {
                sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cPlayer \u00a7e" + args[1] + " \u00a7chas never played on this server!");
            } else {
                double amount;
                try {
                    amount = Double.parseDouble(args[2]);
                }
                catch (NumberFormatException var7) {
                    sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cInvalid value! Use numbers only.");
                    return;
                }
                if (amount <= 0.0) {
                    sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cThe value must be greater than zero!");
                } else {
                    boolean success = this.plugin.getEconomyManager().addBalance(target, amount);
                    if (success) {
                        Player targetPlayer;
                        sender.sendMessage("");
                        sender.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72OPERATION COMPLETED");
                        sender.sendMessage("");
                        sender.sendMessage("  \u00a7f\u2503 \u00a77Added: \u00a7a+" + this.plugin.getEconomyManager().formatBalance(amount));
                        String targetDisplayName = target.getName() != null ? target.getName() : args[1];
                        sender.sendMessage("  \u00a7f\u2503 \u00a77Player: \u00a7f" + targetDisplayName);
                        String var10001 = this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getBalance(target));
                        sender.sendMessage("  \u00a7f\u2503 \u00a77New Balance: \u00a7a" + var10001);
                        sender.sendMessage("");
                        if (target.isOnline() && (targetPlayer = target.getPlayer()) != null) {
                            targetPlayer.sendMessage("");
                            targetPlayer.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72You received \u00a7a\u00a7l" + this.plugin.getEconomyManager().formatBalance(amount));
                            targetPlayer.sendMessage("  \u00a77by an administrator!");
                            targetPlayer.sendMessage("");
                            targetPlayer.sendActionBar("\u00a7a\u00a7l+" + this.plugin.getEconomyManager().formatBalance(amount) + " \u00a77(Admin)");
                        }
                    } else {
                        sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cError adding money!");
                    }
                }
            }
        }
    }

    private void handleTakeCommand(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cCorrect usage: \u00a7e/ecoadmin remove <player> <amount>");
        } else {
            OfflinePlayer target = Bukkit.getOfflinePlayer((String)args[1]);
            if (!target.hasPlayedBefore() && !target.isOnline()) {
                sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cPlayer \u00a7e" + args[1] + " \u00a7chas never played on this server!");
            } else {
                double amount;
                try {
                    amount = Double.parseDouble(args[2]);
                }
                catch (NumberFormatException var7) {
                    sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cInvalid value! Use numbers only.");
                    return;
                }
                if (amount <= 0.0) {
                    sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cThe value must be greater than zero!");
                } else {
                    boolean success = this.plugin.getEconomyManager().removeBalance(target, amount);
                    if (success) {
                        Player targetPlayer;
                        sender.sendMessage("");
                        sender.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72OPERATION COMPLETED");
                        sender.sendMessage("");
                        sender.sendMessage("  \u00a7f\u2503 \u00a77Removed: \u00a7c-" + this.plugin.getEconomyManager().formatBalance(amount));
                        String targetDisplayName = target.getName() != null ? target.getName() : args[1];
                        sender.sendMessage("  \u00a7f\u2503 \u00a77Player: \u00a7f" + targetDisplayName);
                        String var10001 = this.plugin.getEconomyManager().formatBalance(this.plugin.getEconomyManager().getBalance(target));
                        sender.sendMessage("  \u00a7f\u2503 \u00a77New Balance: \u00a7a" + var10001);
                        sender.sendMessage("");
                        if (target.isOnline() && (targetPlayer = target.getPlayer()) != null) {
                            targetPlayer.sendMessage("");
                            targetPlayer.sendMessage("  \u00a7c\u00a7l\u2716 \u00a74" + this.plugin.getEconomyManager().formatBalance(amount) + " \u00a7cwas removed");
                            targetPlayer.sendMessage("  \u00a77from your account by an administrator!");
                            targetPlayer.sendMessage("");
                            targetPlayer.sendActionBar("\u00a7c\u00a7l-" + this.plugin.getEconomyManager().formatBalance(amount) + " \u00a77(Admin)");
                        }
                    } else {
                        sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cError removing money! Check whether the player has enough balance.");
                    }
                }
            }
        }
    }

    private void handleSetCommand(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cCorrect usage: \u00a7e/ecoadmin set <player> <amount>");
        } else {
            OfflinePlayer target = Bukkit.getOfflinePlayer((String)args[1]);
            if (!target.hasPlayedBefore() && !target.isOnline()) {
                sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cPlayer \u00a7e" + args[1] + " \u00a7chas never played on this server!");
            } else {
                double amount;
                try {
                    amount = Double.parseDouble(args[2]);
                }
                catch (NumberFormatException var7) {
                    sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cInvalid value! Use numbers only.");
                    return;
                }
                if (amount < 0.0) {
                    sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cThe value cannot be negative!");
                } else {
                    boolean success = this.plugin.getEconomyManager().setBalance(target, amount);
                    if (success) {
                        Player targetPlayer;
                        sender.sendMessage("");
                        sender.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72OPERATION COMPLETED");
                        sender.sendMessage("");
                        sender.sendMessage("  \u00a7f\u2503 \u00a77Set Balance: \u00a7e" + this.plugin.getEconomyManager().formatBalance(amount));
                        String targetDisplayName = target.getName() != null ? target.getName() : args[1];
                        sender.sendMessage("  \u00a7f\u2503 \u00a77Player: \u00a7f" + targetDisplayName);
                        sender.sendMessage("");
                        if (target.isOnline() && (targetPlayer = target.getPlayer()) != null) {
                            targetPlayer.sendMessage("");
                            targetPlayer.sendMessage("  \u00a7e\u00a7l\u26a0 \u00a76Your balance was set to");
                            targetPlayer.sendMessage("  \u00a7e\u00a7l" + this.plugin.getEconomyManager().formatBalance(amount));
                            targetPlayer.sendMessage("  \u00a77by an administrator!");
                            targetPlayer.sendMessage("");
                            targetPlayer.sendActionBar("\u00a7e\u00a7lBalance: " + this.plugin.getEconomyManager().formatBalance(amount) + " \u00a77(Admin)");
                        }
                    } else {
                        sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cError setting balance!");
                    }
                }
            }
        }
    }

    private void handleResetCommand(CommandSender sender, String[] args) {
        if (args.length != 2) {
            sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cCorrect usage: \u00a7e/ecoadmin reset <player>");
        } else {
            OfflinePlayer target = Bukkit.getOfflinePlayer((String)args[1]);
            if (!target.hasPlayedBefore() && !target.isOnline()) {
                sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cPlayer \u00a7e" + args[1] + " \u00a7chas never played on this server!");
            } else {
                double startingBalance = this.plugin.getConfig().getDouble("economy.starting-balance", 100.0);
                boolean success = this.plugin.getEconomyManager().setBalance(target, startingBalance);
                if (success) {
                    Player targetPlayer;
                    sender.sendMessage("");
                    sender.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72ACCOUNT RESET");
                    sender.sendMessage("");
                    String targetDisplayName = target.getName() != null ? target.getName() : args[1];
                    sender.sendMessage("  \u00a7f\u2503 \u00a77Player: \u00a7f" + targetDisplayName);
                    sender.sendMessage("  \u00a7f\u2503 \u00a77Starting Balance: \u00a7a" + this.plugin.getEconomyManager().formatBalance(startingBalance));
                    sender.sendMessage("");
                    if (target.isOnline() && (targetPlayer = target.getPlayer()) != null) {
                        targetPlayer.sendMessage("");
                        targetPlayer.sendMessage("  \u00a7e\u00a7l\u26a0 \u00a76Your account was reset!");
                        targetPlayer.sendMessage("  \u00a77Starting balance restored.");
                        targetPlayer.sendMessage("");
                    }
                } else {
                    sender.sendMessage("\u00a7c\u00a7l\u2716 \u00a7cError resetting account!");
                }
            }
        }
    }

    private void handleReloadCommand(CommandSender sender) {
        this.plugin.reloadConfig();
        this.plugin.getEconomyManager().saveAllData();
        sender.sendMessage("");
        sender.sendMessage("  \u00a7a\u00a7l\u2713 \u00a72SETTINGS RELOADED");
        sender.sendMessage("  \u00a77All data has been saved.");
        sender.sendMessage("");
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions;
        block6: {
            block4: {
                block5: {
                    completions = new ArrayList<String>();
                    if (!sender.hasPermission("neweconomy.admin")) {
                        return completions;
                    }
                    if (args.length == 1) break block4;
                    if (args.length != 2 || args[0].equalsIgnoreCase("reload")) break block5;
                    for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
                        if (player.getName() == null || !player.getName().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                        completions.add(player.getName());
                    }
                    break block6;
                }
                if (args.length != 3 || args[0].equalsIgnoreCase("reset") || args[0].equalsIgnoreCase("reload")) break block6;
                List<String> amounts = Arrays.asList("100", "500", "1000", "5000", "10000");
                for (String amount : amounts) {
                    if (!amount.startsWith(args[2])) continue;
                    completions.add(amount);
                }
                break block6;
            }
            List<String> amounts = Arrays.asList("give", "remove", "set", "reset", "reload");
            for (String amount : amounts) {
                if (!amount.toLowerCase().startsWith(args[0].toLowerCase())) continue;
                completions.add(amount);
            }
        }
        return completions;
    }
}
