/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.Fine;
import com.neweconomy.plugin.economy.EconomyManager;
import com.neweconomy.plugin.economy.FineManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class FineCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;
    private final FineManager fineManager;
    private final EconomyManager economyManager;

    public FineCommand(NewEconomyPlugin plugin, FineManager fineManager) {
        this.plugin = plugin;
        this.fineManager = fineManager;
        this.economyManager = plugin.getEconomyManager();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player) {
                this.showPlayerFines((Player)sender);
            } else {
                this.showHelp(sender);
            }
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "pay": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage("\u00a7cOnly players can use this command!");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cUsage: /fine pay <code|all>");
                    return true;
                }
                this.handlePayFine((Player)sender, args[1]);
                break;
            }
            case "list": {
                if (sender instanceof Player) {
                    this.showPlayerFines((Player)sender);
                    break;
                }
                this.showAllFines(sender);
                break;
            }
            case "view": 
            case "info": {
                if (args.length < 2) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cUsage: /fine view <code>");
                    return true;
                }
                this.handleViewFine(sender, args[1]);
                break;
            }
            case "apply": 
            case "give": {
                if (!sender.hasPermission("neweconomy.admin")) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cYou don't have permission!");
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cUsage: /fine apply <player> <amount> [reason]");
                    return true;
                }
                this.handleApplyFine(sender, args);
                break;
            }
            case "pardon": {
                if (!sender.hasPermission("neweconomy.admin")) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cYou don't have permission!");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cUsage: /fine pardon <code>");
                    return true;
                }
                this.handlePardonFine(sender, args[1]);
                break;
            }
            case "player": {
                if (!sender.hasPermission("neweconomy.admin")) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cYou don't have permission!");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cUsage: /fine player <name>");
                    return true;
                }
                this.handleViewPlayerFines(sender, args[1]);
                break;
            }
            case "all": {
                if (!sender.hasPermission("neweconomy.admin")) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cYou don't have permission!");
                    return true;
                }
                this.showAllFines(sender);
                break;
            }
            case "clear": {
                if (!sender.hasPermission("neweconomy.admin")) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cYou don't have permission!");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cUsage: /fine clear <player>");
                    return true;
                }
                this.handleClearPlayerFines(sender, args[1]);
                break;
            }
            case "help": {
                this.showHelp(sender);
                break;
            }
            default: {
                if (sender instanceof Player) {
                    this.handlePayFine((Player)sender, args[0]);
                    break;
                }
                this.showHelp(sender);
            }
        }
        return true;
    }

    private void handlePayFine(Player player, String arg) {
        if (arg.equalsIgnoreCase("tudo") || arg.equalsIgnoreCase("all")) {
            this.fineManager.payAllFines(player);
        } else {
            this.fineManager.payFine(player, arg);
        }
    }

    private void handleViewFine(CommandSender sender, String fineCode) {
        Fine fine = this.fineManager.findFineByCode(fineCode);
        if (fine == null) {
            sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cFine not found! Code: \u00a7e" + fineCode);
            return;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                           ");
        sender.sendMessage("\u00a7c\u00a7l       \u26a0 FINE INFORMATION");
        sender.sendMessage("");
        sender.sendMessage("  \u00a77Code: \u00a7e" + fine.getFineCode());
        sender.sendMessage("  \u00a77Amount: \u00a7c" + this.economyManager.formatBalance(fine.getAmount()));
        sender.sendMessage("  \u00a77Player: \u00a7f" + fine.getTargetName());
        sender.sendMessage("  \u00a77Issued by: \u00a7f" + fine.getIssuerName());
        sender.sendMessage("  \u00a77Date: \u00a7f" + sdf.format(new Date(fine.getIssuedTime())));
        sender.sendMessage("  \u00a77Reason: \u00a7f" + fine.getReason());
        sender.sendMessage("");
        if (fine.isActive()) {
            double totalWithFee = this.fineManager.calculateTotalWithLateFee(fine);
            sender.sendMessage("  \u00a77Status: \u00a7c\u00a7lPENDING");
            if (totalWithFee > fine.getAmount()) {
                sender.sendMessage("  \u00a77Value with fine: \u00a7c" + this.economyManager.formatBalance(totalWithFee));
            }
        } else if (fine.isPaid()) {
            sender.sendMessage("  \u00a77Status: \u00a7a\u00a7lPAID");
            sender.sendMessage("  \u00a77Paid on: \u00a7f" + sdf.format(new Date(fine.getPaidTime())));
        } else if (fine.isPardoned()) {
            sender.sendMessage("  \u00a77Status: \u00a7e\u00a7lFORGIVEN");
            sender.sendMessage("  \u00a77Forgiven by: \u00a7f" + fine.getPardonedByName());
            sender.sendMessage("  \u00a77Forgiven on: \u00a7f" + sdf.format(new Date(fine.getPardonedTime())));
        }
        sender.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showPlayerFines(Player player) {
        List<Fine> activeFines = this.fineManager.getPlayerActiveFines(player.getUniqueId());
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7c\u00a7l           \u26a0 YOUR FINES");
        player.sendMessage("");
        if (activeFines.isEmpty()) {
            player.sendMessage("  \u00a7aYou don't have any pending fines!");
            player.sendMessage("");
            player.sendMessage("  \u00a77Keep it up! \ud83d\udc4d");
        } else {
            double totalDebt = this.fineManager.getPlayerTotalDebt(player.getUniqueId());
            player.sendMessage("  \u00a77Pending fines: \u00a7c" + activeFines.size());
            player.sendMessage("  \u00a77Total debt: \u00a7c\u00a7l" + this.economyManager.formatBalance(totalDebt));
            player.sendMessage("");
            int count = 0;
            for (Fine fine : activeFines) {
                if (count >= 5) {
                    player.sendMessage("  \u00a77... and " + (activeFines.size() - 5) + " more fines");
                    break;
                }
                double total = this.fineManager.calculateTotalWithLateFee(fine);
                String feeIndicator = total > fine.getAmount() ? " \u00a7c*" : "";
                player.sendMessage("  \u00a7c\u25cf \u00a77[\u00a7e" + fine.getFineCode() + "\u00a77] \u00a7c" + this.economyManager.formatBalance(total) + feeIndicator);
                player.sendMessage("    \u00a77Reason: \u00a7f" + this.truncate(fine.getReason(), 30));
                ++count;
            }
            player.sendMessage("");
            player.sendMessage("  \u00a7eUse /fine pay <code> \u00a77to pay");
            player.sendMessage("  \u00a7eUse /fine pay all \u00a77to pay all");
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showAllFines(CommandSender sender) {
        List<Fine> allFines = this.fineManager.getAllActiveFines();
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                           ");
        sender.sendMessage("\u00a7c\u00a7l        \u26a0 ALL ACTIVE FINES");
        sender.sendMessage("");
        if (allFines.isEmpty()) {
            sender.sendMessage("  \u00a7aNo active fines on the server!");
        } else {
            sender.sendMessage("  \u00a77Total fines: \u00a7c" + allFines.size());
            sender.sendMessage("  \u00a77Total amount: \u00a7c" + this.economyManager.formatBalance(this.fineManager.getTotalUnpaidFines()));
            sender.sendMessage("");
            int count = 0;
            for (Fine fine : allFines) {
                if (count >= 10) {
                    sender.sendMessage("  \u00a77... and " + (allFines.size() - 10) + " more fines");
                    break;
                }
                sender.sendMessage("  \u00a7c\u25cf \u00a7f" + fine.getTargetName() + " \u00a77[\u00a7e" + fine.getFineCode() + "\u00a77]");
                sender.sendMessage("    \u00a7c" + this.economyManager.formatBalance(fine.getAmount()) + " \u00a77- \u00a7f" + this.truncate(fine.getReason(), 25));
                ++count;
            }
        }
        sender.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void handleApplyFine(CommandSender sender, String[] args) {
        String issuerName;
        UUID issuerId;
        Fine fine;
        double amount;
        String targetName = args[1];
        Player target = Bukkit.getPlayer((String)targetName);
        if (target == null) {
            sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cPlayer not found or offline!");
            return;
        }
        try {
            amount = Double.parseDouble(args[2]);
        }
        catch (NumberFormatException e) {
            sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cInvalid value! Use numbers only.");
            return;
        }
        if (amount <= 0.0) {
            sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cThe value must be greater than zero!");
            return;
        }
        String reason = "No reason specified";
        if (args.length > 3) {
            StringBuilder sb = new StringBuilder();
            for (int i = 3; i < args.length; ++i) {
                sb.append(args[i]);
                if (i >= args.length - 1) continue;
                sb.append(" ");
            }
            reason = sb.toString();
        }
        if ((fine = this.fineManager.issueFine(issuerId = sender instanceof Player ? ((Player)sender).getUniqueId() : null, issuerName = sender instanceof Player ? sender.getName() : "Console", target, amount, reason)) != null) {
            sender.sendMessage("");
            sender.sendMessage("\u00a7a\u00a7l[Fine] \u00a7aFine applied successfully!");
            sender.sendMessage("\u00a77  Code: \u00a7e" + fine.getFineCode());
            sender.sendMessage("\u00a77  Player: \u00a7f" + target.getName());
            sender.sendMessage("\u00a77  Amount: \u00a7c" + this.economyManager.formatBalance(amount));
            sender.sendMessage("\u00a77  Reason: \u00a7f" + reason);
        } else {
            sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cError applying fine!");
        }
    }

    private void handlePardonFine(CommandSender sender, String fineCode) {
        UUID pardonerId;
        String pardonerName = sender instanceof Player ? sender.getName() : "Console";
        UUID uUID = pardonerId = sender instanceof Player ? ((Player)sender).getUniqueId() : null;
        if (this.fineManager.pardonFine(pardonerId, pardonerName, fineCode)) {
            sender.sendMessage("\u00a7a\u00a7l[Fine] \u00a7aFine \u00a7e" + fineCode.toUpperCase() + " \u00a7aforgiven successfully!");
        } else {
            sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cFine not found or already resolved!");
        }
    }

    private void handleViewPlayerFines(CommandSender sender, String playerName) {
        OfflinePlayer target = Bukkit.getOfflinePlayer((String)playerName);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cPlayer not found!");
            return;
        }
        List<Fine> fines = this.fineManager.getPlayerAllFines(target.getUniqueId());
        List<Fine> activeFines = this.fineManager.getPlayerActiveFines(target.getUniqueId());
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                           ");
        sender.sendMessage("\u00a7c\u00a7l      \u26a0 FINES OF " + target.getName().toUpperCase());
        sender.sendMessage("");
        if (fines.isEmpty()) {
            sender.sendMessage("  \u00a77This player has no fines.");
        } else {
            sender.sendMessage("  \u00a77Active fines: \u00a7c" + activeFines.size());
            sender.sendMessage("  \u00a77Total history: \u00a7f" + fines.size());
            if (!activeFines.isEmpty()) {
                sender.sendMessage("  \u00a77Current debt: \u00a7c" + this.economyManager.formatBalance(this.fineManager.getPlayerTotalDebt(target.getUniqueId())));
            }
            sender.sendMessage("");
            int count = 0;
            for (Fine fine : fines) {
                if (count >= 10) {
                    sender.sendMessage("  \u00a77... and " + (fines.size() - 10) + " more fines");
                    break;
                }
                String status = fine.isActive() ? "\u00a7c[PENDING]" : (fine.isPaid() ? "\u00a7a[PAID]" : "\u00a7e[FORGIVEN]");
                sender.sendMessage("  " + status + " \u00a77[\u00a7e" + fine.getFineCode() + "\u00a77] \u00a7f" + this.economyManager.formatBalance(fine.getAmount()));
                ++count;
            }
        }
        sender.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void handleClearPlayerFines(CommandSender sender, String playerName) {
        OfflinePlayer target = Bukkit.getOfflinePlayer((String)playerName);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            sender.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cPlayer not found!");
            return;
        }
        int count = this.fineManager.getPlayerActiveFines(target.getUniqueId()).size();
        if (count == 0) {
            sender.sendMessage("\u00a7e\u00a7l[Fine] \u00a7eThis player has no active fines!");
            return;
        }
        this.fineManager.adminClearPlayerFines(target.getUniqueId());
        sender.sendMessage("\u00a7a\u00a7l[Fine] \u00a7aAll \u00a7e" + count + " \u00a7afines for \u00a7f" + target.getName() + " \u00a7ahave been forgiven!");
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage("\u00a78\u00a7m                                           ");
        sender.sendMessage("\u00a7c\u00a7l          \u26a0 FINE COMMANDS");
        sender.sendMessage("");
        sender.sendMessage("  \u00a7e/fine \u00a77- View your pending fines");
        sender.sendMessage("  \u00a7e/fine pay <code> \u00a77- Pay a fine");
        sender.sendMessage("  \u00a7e/fine pay all \u00a77- Pay all fines");
        sender.sendMessage("  \u00a7e/fine view <code> \u00a77- View details");
        if (sender.hasPermission("neweconomy.admin")) {
            sender.sendMessage("");
            sender.sendMessage("  \u00a7c\u00a7l\u25b8 \u00a7fAdmin Commands");
            sender.sendMessage("");
            sender.sendMessage("  \u00a7c/fine apply <player> <amount> [reason]");
            sender.sendMessage("    \u00a78\u2192 \u00a77Fine a player");
            sender.sendMessage("  \u00a7c/fine pardon <code>");
            sender.sendMessage("    \u00a78\u2192 \u00a77Forgive a fine");
            sender.sendMessage("  \u00a7c/fine player <name>");
            sender.sendMessage("    \u00a78\u2192 \u00a77View a player's fines");
            sender.sendMessage("  \u00a7c/fine all");
            sender.sendMessage("    \u00a78\u2192 \u00a77View all active fines");
            sender.sendMessage("  \u00a7c/fine clear <player>");
            sender.sendMessage("    \u00a78\u2192 \u00a77Forgive all fines for a player");
        }
        sender.sendMessage("\u00a78\u00a7m                                           ");
    }

    private String truncate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - 3) + "...";
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String sub;
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            ArrayList<String> subcommands = new ArrayList<String>(Arrays.asList("pay", "list", "view", "help"));
            if (sender.hasPermission("neweconomy.admin")) {
                subcommands.addAll(Arrays.asList("apply", "pardon", "player", "all", "clear"));
            }
            for (String sub2 : subcommands) {
                if (!sub2.toLowerCase().startsWith(args[0].toLowerCase())) continue;
                completions.add(sub2);
            }
            if (sender instanceof Player) {
                for (Fine fine : this.fineManager.getPlayerActiveFines(((Player)sender).getUniqueId())) {
                    if (!fine.getFineCode().toLowerCase().startsWith(args[0].toLowerCase())) continue;
                    completions.add(fine.getFineCode());
                }
            }
        } else if (args.length == 2) {
            String sub3 = args[0].toLowerCase();
            if (sub3.equals("pay") || sub3.equals("pay")) {
                completions.add("tudo");
                if (sender instanceof Player) {
                    for (Fine fine : this.fineManager.getPlayerActiveFines(((Player)sender).getUniqueId())) {
                        if (!fine.getFineCode().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                        completions.add(fine.getFineCode());
                    }
                }
            } else if (sub3.equals("view") || sub3.equals("view") || sub3.equals("info") || sub3.equals("pardon") || sub3.equals("pardon")) {
                if (sender.hasPermission("neweconomy.admin")) {
                    for (Fine fine : this.fineManager.getAllActiveFines()) {
                        if (!fine.getFineCode().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                        completions.add(fine.getFineCode());
                    }
                } else if (sender instanceof Player) {
                    for (Fine fine : this.fineManager.getPlayerActiveFines(((Player)sender).getUniqueId())) {
                        if (!fine.getFineCode().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                        completions.add(fine.getFineCode());
                    }
                }
            } else if ((sub3.equals("apply") || sub3.equals("apply") || sub3.equals("give") || sub3.equals("player") || sub3.equals("player") || sub3.equals("clear") || sub3.equals("clear")) && sender.hasPermission("neweconomy.admin")) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (!p.getName().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                    completions.add(p.getName());
                }
            }
        } else if (args.length == 3 && ((sub = args[0].toLowerCase()).equals("apply") || sub.equals("apply") || sub.equals("give")) && sender.hasPermission("neweconomy.admin")) {
            completions.addAll(Arrays.asList("50", "100", "500", "1000", "5000"));
        }
        return completions.stream().filter(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase())).collect(Collectors.toList());
    }
}
