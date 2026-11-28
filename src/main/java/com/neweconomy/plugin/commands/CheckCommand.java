/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.Check;
import com.neweconomy.plugin.economy.CheckManager;
import com.neweconomy.plugin.economy.EconomyManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class CheckCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;
    private final CheckManager checkManager;
    private final EconomyManager economyManager;

    public CheckCommand(NewEconomyPlugin plugin, CheckManager checkManager) {
        this.plugin = plugin;
        this.checkManager = checkManager;
        this.economyManager = plugin.getEconomyManager();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player)sender;
        if (args.length == 0) {
            this.showHelp(player);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "create": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cUsage: /check create <amount> [memo]");
                    return true;
                }
                this.handleCreateCheck(player, args);
                break;
            }
            case "cash": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cUsage: /check cash <code>");
                    return true;
                }
                this.handleCashCheck(player, args[1]);
                break;
            }
            case "cancel": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cUsage: /check cancel <code>");
                    return true;
                }
                this.handleCancelCheck(player, args[1]);
                break;
            }
            case "view": 
            case "info": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cUsage: /check view <code>");
                    return true;
                }
                this.handleViewCheck(player, args[1]);
                break;
            }
            case "list": {
                this.showMyChecks(player);
                break;
            }
            case "help": {
                this.showHelp(player);
                break;
            }
            case "admin": {
                if (!player.hasPermission("neweconomy.admin")) {
                    player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cYou don't have permission!");
                    return true;
                }
                this.handleAdminCommand(player, args);
                break;
            }
            default: {
                this.handleCashCheck(player, args[0]);
            }
        }
        return true;
    }

    private void handleCreateCheck(Player player, String[] args) {
        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        }
        catch (NumberFormatException e) {
            player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cInvalid value! Use numbers only.");
            return;
        }
        if (amount <= 0.0) {
            player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cThe value must be greater than zero!");
            return;
        }
        String memo = null;
        if (args.length > 2) {
            StringBuilder sb = new StringBuilder();
            for (int i = 2; i < args.length; ++i) {
                sb.append(args[i]);
                if (i >= args.length - 1) continue;
                sb.append(" ");
            }
            memo = sb.toString();
        }
        this.checkManager.createCheck(player, amount, memo);
    }

    private void handleCashCheck(Player player, String checkCode) {
        this.checkManager.cashCheck(player, checkCode);
    }

    private void handleCancelCheck(Player player, String checkCode) {
        this.checkManager.cancelCheck(player, checkCode);
    }

    private void handleViewCheck(Player player, String checkCode) {
        Check check = this.checkManager.findCheckByCode(checkCode);
        if (check == null) {
            player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cCheck not found! Code: \u00a7e" + checkCode);
            return;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7a\u00a7l      \ud83d\udcdc CHECK INFORMATION");
        player.sendMessage("");
        player.sendMessage("  \u00a77Code: \u00a7e" + check.getCheckCode());
        player.sendMessage("  \u00a77Amount: \u00a7a" + this.economyManager.formatBalance(check.getAmount()));
        player.sendMessage("  \u00a77Issued by: \u00a7f" + check.getIssuerName());
        player.sendMessage("  \u00a77Issue date: \u00a7f" + sdf.format(new Date(check.getCreatedTime())));
        if (check.getMemo() != null && !check.getMemo().isEmpty()) {
            player.sendMessage("  \u00a77Memo: \u00a7f" + check.getMemo());
        }
        player.sendMessage("");
        if (check.isValid()) {
            player.sendMessage("  \u00a77Status: \u00a7a\u00a7lVALID");
            player.sendMessage("");
            player.sendMessage("  \u00a7eUse /check cash " + check.getCheckCode());
        } else if (check.isCashed()) {
            player.sendMessage("  \u00a77Status: \u00a7c\u00a7lALREADY CASHED");
            player.sendMessage("  \u00a77Cashed by: \u00a7f" + check.getCashedByName());
            player.sendMessage("  \u00a77Date: \u00a7f" + sdf.format(new Date(check.getCashedTime())));
        } else if (check.isCancelled()) {
            player.sendMessage("  \u00a77Status: \u00a7e\u00a7lCANCELLED/EXPIRED");
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showMyChecks(Player player) {
        List<Check> activeChecks = this.checkManager.getPlayerActiveChecks(player.getUniqueId());
        List<Check> allChecks = this.checkManager.getPlayerIssuedChecks(player.getUniqueId());
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7a\u00a7l           \ud83d\udccb YOUR CHECKS");
        player.sendMessage("");
        if (allChecks.isEmpty()) {
            player.sendMessage("  \u00a77You haven't issued any checks.");
            player.sendMessage("");
            player.sendMessage("  \u00a7eUse /check create <amount> [memo]");
        } else {
            player.sendMessage("  \u00a77Active checks: \u00a7e" + activeChecks.size());
            player.sendMessage("");
            int count = 0;
            for (Check check : allChecks) {
                if (count >= 10) {
                    player.sendMessage("  \u00a77... and " + (allChecks.size() - 10) + " more checks");
                    break;
                }
                String status = check.isValid() ? "\u00a7a\u25cf" : (check.isCashed() ? "\u00a7c\u2713" : "\u00a7e\u2717");
                player.sendMessage("  " + status + " \u00a77[\u00a7e" + check.getCheckCode() + "\u00a77] \u00a7a" + this.economyManager.formatBalance(check.getAmount()) + (String)(check.getMemo() != null && !check.getMemo().isEmpty() ? " \u00a77- \u00a7f" + check.getMemo() : ""));
                ++count;
            }
            if (!activeChecks.isEmpty()) {
                double totalActive = activeChecks.stream().mapToDouble(Check::getAmount).sum();
                player.sendMessage("");
                player.sendMessage("  \u00a77Total active checks: \u00a7e" + this.economyManager.formatBalance(totalActive));
            }
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showHelp(Player player) {
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7a\u00a7l         \ud83d\udcdc CHECK COMMANDS");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/check create <amount> [memo]");
        player.sendMessage("    \u00a78\u2192 \u00a77Issue a new check");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/check cash <code>");
        player.sendMessage("    \u00a78\u2192 \u00a77Cash a check and receive its value");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/check cancel <code>");
        player.sendMessage("    \u00a78\u2192 \u00a77Cancel a check you issued");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/check view <code>");
        player.sendMessage("    \u00a78\u2192 \u00a77View check information");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/check list");
        player.sendMessage("    \u00a78\u2192 \u00a77View your issued checks");
        player.sendMessage("");
        player.sendMessage("  \u00a77Minimum amount: \u00a7e" + this.economyManager.formatBalance(this.checkManager.getMinCheckAmount()));
        player.sendMessage("  \u00a77Maximum amount: \u00a7e" + this.economyManager.formatBalance(this.checkManager.getMaxCheckAmount()));
        player.sendMessage("  \u00a77Issuance fee: \u00a7c" + this.checkManager.getCheckFee() + "%");
        player.sendMessage("  \u00a77Validity: \u00a7f" + this.checkManager.getCheckExpirationDays() + " days");
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void handleAdminCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("\u00a7c\u00a7l[Check Admin] \u00a7cUsage:");
            player.sendMessage("\u00a7c  /check admin create <amount> [memo] \u00a77- Create admin check");
            player.sendMessage("\u00a7c  /check admin cancel <code> \u00a77- Cancel any check");
            player.sendMessage("\u00a7c  /check admin info \u00a77- View statistics");
            player.sendMessage("\u00a7c  /check admin clear \u00a77- Clear expired checks");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "create": {
                if (args.length < 3) {
                    player.sendMessage("\u00a7c\u00a7l[Check Admin] \u00a7cUsage: /check admin create <amount> [memo]");
                    return;
                }
                try {
                    double amount = Double.parseDouble(args[2]);
                    String memo = null;
                    if (args.length > 3) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 3; i < args.length; ++i) {
                            sb.append(args[i]);
                            if (i >= args.length - 1) continue;
                            sb.append(" ");
                        }
                        memo = sb.toString();
                    }
                    Check check = this.checkManager.adminCreateCheck(amount, memo);
                    player.sendMessage("\u00a7a\u00a7l[Check Admin] \u00a7aCheck created! Code: \u00a7e" + check.getCheckCode());
                    player.sendMessage("\u00a77Amount: \u00a7a" + this.economyManager.formatBalance(check.getAmount()));
                }
                catch (NumberFormatException e) {
                    player.sendMessage("\u00a7c\u00a7l[Check Admin] \u00a7cInvalid value!");
                }
                break;
            }
            case "cancel": {
                if (args.length < 3) {
                    player.sendMessage("\u00a7c\u00a7l[Check Admin] \u00a7cUsage: /check admin cancel <code>");
                    return;
                }
                this.checkManager.adminCancelCheck(args[2]);
                player.sendMessage("\u00a7a\u00a7l[Check Admin] \u00a7aCheck cancelled (if it existed)!");
                break;
            }
            case "info": 
            case "stats": {
                player.sendMessage("");
                player.sendMessage("\u00a7a\u00a7l[Check Admin] \u00a7aStatistics:");
                player.sendMessage("\u00a77  Active checks: \u00a7e" + this.checkManager.getActiveCheckCount());
                player.sendMessage("\u00a77  Total active value: \u00a7a" + this.economyManager.formatBalance(this.checkManager.getTotalActiveCheckValue()));
                break;
            }
            case "clear": {
                this.checkManager.clearExpiredChecks();
                player.sendMessage("\u00a7a\u00a7l[Check Admin] \u00a7aExpired/used checks cleared!");
                break;
            }
            default: {
                player.sendMessage("\u00a7c\u00a7l[Check Admin] \u00a7cInvalid subcommand!");
            }
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            List<String> subcommands = Arrays.asList("create", "cash", "cancel", "view", "list", "help");
            if (sender.hasPermission("neweconomy.admin")) {
                subcommands = new ArrayList<String>(subcommands);
                subcommands.add("admin");
            }
            for (String sub : subcommands) {
                if (!sub.toLowerCase().startsWith(args[0].toLowerCase())) continue;
                completions.add(sub);
            }
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("create") || sub.equals("create") || sub.equals("create")) {
                completions.addAll(Arrays.asList("10", "50", "100", "500", "1000", "5000"));
            } else if (sub.equals("cash") || sub.equals("cash") || sub.equals("cash") || sub.equals("cancel") || sub.equals("cancel") || sub.equals("view") || sub.equals("view") || sub.equals("info")) {
                if (sender instanceof Player) {
                    Player player = (Player)sender;
                    for (Check check : this.checkManager.getPlayerActiveChecks(player.getUniqueId())) {
                        if (!check.getCheckCode().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                        completions.add(check.getCheckCode());
                    }
                }
            } else if (sub.equals("admin") && sender.hasPermission("neweconomy.admin")) {
                completions.addAll(Arrays.asList("create", "cancel", "info", "clear"));
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("create")) {
            completions.addAll(Arrays.asList("100", "500", "1000", "5000", "10000"));
        }
        return completions.stream().filter(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase())).collect(Collectors.toList());
    }
}
