/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.Bounty;
import com.neweconomy.plugin.economy.BountyManager;
import com.neweconomy.plugin.economy.EconomyManager;
import java.util.ArrayList;
import java.util.Arrays;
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

public class BountyCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;
    private final BountyManager bountyManager;
    private final EconomyManager economyManager;

    public BountyCommand(NewEconomyPlugin plugin, BountyManager bountyManager) {
        this.plugin = plugin;
        this.bountyManager = bountyManager;
        this.economyManager = plugin.getEconomyManager();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player)sender;
        if (args.length == 0) {
            this.showBountyList(player);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "place": 
            case "add": {
                if (args.length < 3) {
                    player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cUsage: /bounty place <player> <amount> [reason]");
                    return true;
                }
                this.handlePlaceBounty(player, args);
                break;
            }
            case "increase": {
                if (args.length < 3) {
                    player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cUsage: /bounty increase <player> <amount>");
                    return true;
                }
                this.handleIncreaseBounty(player, args);
                break;
            }
            case "view": 
            case "info": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cUsage: /bounty view <player>");
                    return true;
                }
                this.handleViewBounty(player, args[1]);
                break;
            }
            case "list": {
                this.showBountyList(player);
                break;
            }
            case "top": 
            case "ranking": {
                this.showTopBounties(player);
                break;
            }
            case "mine": {
                this.showMyBounties(player);
                break;
            }
            case "history": {
                this.showHistory(player);
                break;
            }
            case "help": {
                this.showHelp(player);
                break;
            }
            case "admin": {
                if (!player.hasPermission("neweconomy.admin")) {
                    player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cYou don't have permission!");
                    return true;
                }
                this.handleAdminCommand(player, args);
                break;
            }
            default: {
                if (args.length >= 2) {
                    String[] newArgs = new String[args.length + 1];
                    newArgs[0] = "place";
                    System.arraycopy(args, 0, newArgs, 1, args.length);
                    this.handlePlaceBounty(player, newArgs);
                    break;
                }
                this.showHelp(player);
            }
        }
        return true;
    }

    private void handlePlaceBounty(Player player, String[] args) {
        double amount;
        String targetName = args[1];
        Player target = Bukkit.getPlayer((String)targetName);
        if (target == null) {
            player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cPlayer not found or offline!");
            return;
        }
        try {
            amount = Double.parseDouble(args[2]);
        }
        catch (NumberFormatException e) {
            player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cInvalid value! Use numbers only.");
            return;
        }
        if (amount <= 0.0) {
            player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cThe value must be greater than zero!");
            return;
        }
        String reason = null;
        if (args.length > 3) {
            StringBuilder sb = new StringBuilder();
            for (int i = 3; i < args.length; ++i) {
                sb.append(args[i]);
                if (i >= args.length - 1) continue;
                sb.append(" ");
            }
            reason = sb.toString();
        }
        this.bountyManager.placeBounty(player, target, amount, reason);
    }

    private void handleIncreaseBounty(Player player, String[] args) {
        double amount;
        String targetName = args[1];
        OfflinePlayer target = Bukkit.getOfflinePlayer((String)targetName);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cPlayer not found!");
            return;
        }
        if (!this.bountyManager.hasBounty(target.getUniqueId())) {
            player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cThis player has no active bounty!");
            player.sendMessage("\u00a77Use \u00a7e/bounty place <player> <amount> \u00a77to create a new one.");
            return;
        }
        try {
            amount = Double.parseDouble(args[2]);
        }
        catch (NumberFormatException e) {
            player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cInvalid value!");
            return;
        }
        if (amount <= 0.0) {
            player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cThe value must be greater than zero!");
            return;
        }
        this.bountyManager.increaseBounty(player, target.getUniqueId(), amount);
    }

    private void handleViewBounty(Player player, String targetName) {
        OfflinePlayer target = Bukkit.getOfflinePlayer((String)targetName);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            player.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cPlayer not found!");
            return;
        }
        Bounty bounty = this.bountyManager.getBounty(target.getUniqueId());
        if (bounty == null) {
            player.sendMessage("\u00a77\u00a7l[Bounty] \u00a77This player has no active bounty.");
            return;
        }
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7c\u00a7l      \ud83d\udcb0 BOUNTY - " + bounty.getTargetName());
        player.sendMessage("");
        player.sendMessage("  \u00a77Amount: \u00a7a\u00a7l" + this.economyManager.formatBalance(bounty.getAmount()));
        player.sendMessage("  \u00a77Placed by: \u00a7f" + bounty.getPlacerName());
        player.sendMessage("  \u00a77Reason: \u00a7f" + bounty.getReason());
        player.sendMessage("  \u00a77Active for: \u00a7e" + this.formatTime(bounty.getAgeInHours()));
        player.sendMessage("");
        player.sendMessage("  \u00a7c\u00a7oKill this player to collect the bounty!");
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showBountyList(Player player) {
        List<Bounty> bounties = this.bountyManager.getActiveBounties();
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7c\u00a7l          \ud83d\udc80 ACTIVE BOUNTIES");
        player.sendMessage("");
        if (bounties.isEmpty()) {
            player.sendMessage("  \u00a77No active bounties at the moment.");
            player.sendMessage("");
            player.sendMessage("  \u00a7eUse /bounty place <player> <amount>");
        } else {
            player.sendMessage("  \u00a77Total pool: \u00a7a" + this.economyManager.formatBalance(this.bountyManager.getTotalBountyPool()));
            player.sendMessage("");
            int count = 0;
            for (Bounty bounty : bounties) {
                if (count >= 10) {
                    player.sendMessage("  \u00a77... and " + (bounties.size() - 10) + " more bounties");
                    break;
                }
                String status = "";
                Player targetPlayer = Bukkit.getPlayer((UUID)bounty.getTargetId());
                status = targetPlayer != null && targetPlayer.isOnline() ? " \u00a7a\u25cf" : " \u00a7c\u25cf";
                player.sendMessage("  \u00a7f" + bounty.getTargetName() + status + " \u00a77- \u00a7a" + this.economyManager.formatBalance(bounty.getAmount()));
                ++count;
            }
        }
        player.sendMessage("");
        player.sendMessage("  \u00a7e/bounty view <player> \u00a77- View details");
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showTopBounties(Player player) {
        List<Bounty> topBounties = this.bountyManager.getTopBounties(10);
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7c\u00a7l       \ud83c\udfc6 TOP 10 BOUNTIES");
        player.sendMessage("");
        if (topBounties.isEmpty()) {
            player.sendMessage("  \u00a77No active bounties at the moment.");
        } else {
            int rank = 1;
            for (Bounty bounty : topBounties) {
                Object medal = "";
                String color = "\u00a7f";
                if (rank == 1) {
                    medal = "\u00a76\u00a7l\ud83e\udd47 ";
                    color = "\u00a76";
                } else if (rank == 2) {
                    medal = "\u00a77\u00a7l\ud83e\udd48 ";
                    color = "\u00a77";
                } else if (rank == 3) {
                    medal = "\u00a7c\u00a7l\ud83e\udd49 ";
                    color = "\u00a7c";
                } else {
                    medal = "\u00a78#" + rank + " ";
                }
                player.sendMessage("  " + (String)medal + color + bounty.getTargetName() + " \u00a77- \u00a7a" + this.economyManager.formatBalance(bounty.getAmount()));
                ++rank;
            }
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showMyBounties(Player player) {
        List<Bounty> myBounties = this.bountyManager.getPlayerPlacedBounties(player.getUniqueId());
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7e\u00a7l      \ud83d\udcb0 YOUR ACTIVE BOUNTIES");
        player.sendMessage("");
        if (myBounties.isEmpty()) {
            player.sendMessage("  \u00a77You haven't placed any bounties.");
        } else {
            double total = 0.0;
            for (Bounty bounty : myBounties) {
                player.sendMessage("  \u00a7f" + bounty.getTargetName() + " \u00a77- \u00a7a" + this.economyManager.formatBalance(bounty.getAmount()));
                total += bounty.getAmount();
            }
            player.sendMessage("");
            player.sendMessage("  \u00a77Total invested: \u00a7e" + this.economyManager.formatBalance(total));
        }
        Bounty onMe = this.bountyManager.getBounty(player.getUniqueId());
        if (onMe != null) {
            player.sendMessage("");
            player.sendMessage("  \u00a7c\u00a7l\u26a0 There is a bounty of " + this.economyManager.formatBalance(onMe.getAmount()) + " on you!");
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showHistory(Player player) {
        List<Bounty> history = this.bountyManager.getPlayerBountyHistory(player.getUniqueId());
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7e\u00a7l       \ud83d\udcdc YOUR BOUNTY HISTORY");
        player.sendMessage("");
        if (history.isEmpty()) {
            player.sendMessage("  \u00a77You have no bounty history.");
        } else {
            int count = 0;
            for (Bounty bounty : history) {
                if (count >= 10) {
                    player.sendMessage("  \u00a77... and " + (history.size() - 10) + " more entries");
                    break;
                }
                String status = bounty.isClaimed() ? "\u00a7a[COLLECTED]" : "\u00a7e[EXPIRED]";
                String role = bounty.getPlacerId() != null && bounty.getPlacerId().equals(player.getUniqueId()) ? "\u00a77You \u2192 \u00a7f" + bounty.getTargetName() : (bounty.getTargetId().equals(player.getUniqueId()) ? "\u00a7f" + bounty.getPlacerName() + " \u00a77\u2192 \u00a7fYou" : (bounty.getClaimerId() != null && bounty.getClaimerId().equals(player.getUniqueId()) ? "\u00a7aYou collected \u00a77from \u00a7f" + bounty.getTargetName() : "\u00a7f" + bounty.getPlacerName() + " \u00a77\u2192 \u00a7f" + bounty.getTargetName()));
                player.sendMessage("  " + status + " " + role + " \u00a77- \u00a7e" + this.economyManager.formatBalance(bounty.getAmount()));
                ++count;
            }
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showHelp(Player player) {
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7c\u00a7l          \ud83d\udc80 BOUNTY COMMANDS");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/bounty \u00a77- List active bounties");
        player.sendMessage("  \u00a7e/bounty place <player> <amount> [reason]");
        player.sendMessage("    \u00a78\u2192 \u00a77Place a bounty on someone");
        player.sendMessage("  \u00a7e/bounty increase <player> <amount>");
        player.sendMessage("    \u00a78\u2192 \u00a77Increase an existing bounty");
        player.sendMessage("  \u00a7e/bounty view <player> \u00a77- View details");
        player.sendMessage("  \u00a7e/bounty top \u00a77- View highest bounties");
        player.sendMessage("  \u00a7e/bounty minhas \u00a77- View your bounties");
        player.sendMessage("  \u00a7e/bounty history \u00a77- View history");
        player.sendMessage("");
        player.sendMessage("  \u00a77Minimum amount: \u00a7e" + this.economyManager.formatBalance(this.bountyManager.getMinBountyAmount()));
        player.sendMessage("  \u00a77Maximum amount: \u00a7e" + this.economyManager.formatBalance(this.bountyManager.getMaxBountyAmount()));
        player.sendMessage("  \u00a77Fee: \u00a7c" + this.bountyManager.getBountyTax() + "%");
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void handleAdminCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("\u00a7c\u00a7l[Bounty Admin] \u00a7cUsage:");
            player.sendMessage("\u00a7c  /bounty admin remove <player> \u00a77- Remove bounty");
            player.sendMessage("\u00a7c  /bounty admin set <player> <amount> \u00a77- Set value");
            player.sendMessage("\u00a7c  /bounty admin clear \u00a77- Clear all (with refund)");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "remove": {
                if (args.length < 3) {
                    player.sendMessage("\u00a7c\u00a7l[Bounty Admin] \u00a7cUsage: /bounty admin remove <player>");
                    return;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer((String)args[2]);
                if (this.bountyManager.removeBounty(target.getUniqueId(), true)) {
                    player.sendMessage("\u00a7a\u00a7l[Bounty Admin] \u00a7aBounty removed from \u00a7f" + target.getName());
                    break;
                }
                player.sendMessage("\u00a7c\u00a7l[Bounty Admin] \u00a7cPlayer has no active bounty!");
                break;
            }
            case "set": {
                if (args.length < 4) {
                    player.sendMessage("\u00a7c\u00a7l[Bounty Admin] \u00a7cUsage: /bounty admin set <player> <amount>");
                    return;
                }
                OfflinePlayer setTarget = Bukkit.getOfflinePlayer((String)args[2]);
                try {
                    double amount = Double.parseDouble(args[3]);
                    this.bountyManager.adminSetBounty(setTarget.getUniqueId(), setTarget.getName(), amount, "Admin bounty");
                    player.sendMessage("\u00a7a\u00a7l[Bounty Admin] \u00a7aBounty for \u00a7e" + this.economyManager.formatBalance(amount) + " \u00a7aset to \u00a7f" + setTarget.getName());
                }
                catch (NumberFormatException e) {
                    player.sendMessage("\u00a7c\u00a7l[Bounty Admin] \u00a7cInvalid value!");
                }
                break;
            }
            case "clear": {
                this.bountyManager.clearAllBounties(true);
                player.sendMessage("\u00a7a\u00a7l[Bounty Admin] \u00a7aAll bounties have been removed!");
                break;
            }
            default: {
                player.sendMessage("\u00a7c\u00a7l[Bounty Admin] \u00a7cInvalid subcommand!");
            }
        }
    }

    private String formatTime(long hours) {
        long days;
        if (hours < 1L) {
            return "menos de 1 hora";
        }
        if (hours < 24L) {
            return hours + " hora" + (hours > 1L ? "s" : "");
        }
        days = hours / 24L;
        return days + " dia" + (days > 1L ? "s" : "");
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions;
        block10: {
            block11: {
                String sub;
                block12: {
                    block9: {
                        completions = new ArrayList<String>();
                        if (args.length != 1) break block9;
                        List<String> subcommands = Arrays.asList("place", "increase", "view", "list", "top", "mine", "history", "help");
                        if (sender.hasPermission("neweconomy.admin")) {
                            subcommands = new ArrayList<String>(subcommands);
                            subcommands.add("admin");
                        }
                        for (String sub2 : subcommands) {
                            if (!sub2.toLowerCase().startsWith(args[0].toLowerCase())) continue;
                            completions.add(sub2);
                        }
                        for (Player p : Bukkit.getOnlinePlayers()) {
                            if (p.equals((Object)sender) || !p.getName().toLowerCase().startsWith(args[0].toLowerCase())) continue;
                            completions.add(p.getName());
                        }
                        break block10;
                    }
                    if (args.length != 2) break block11;
                    sub = args[0].toLowerCase();
                    if (!sub.equals("place") && !sub.equals("place") && !sub.equals("add") && !sub.equals("increase") && !sub.equals("increase") && !sub.equals("view") && !sub.equals("view") && !sub.equals("info")) break block12;
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        if (p.equals((Object)sender) || !p.getName().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                        completions.add(p.getName());
                    }
                    break block10;
                }
                if (!sub.equals("admin") || !sender.hasPermission("neweconomy.admin")) break block10;
                completions.addAll(Arrays.asList("remove", "set", "clear"));
                break block10;
            }
            if (args.length == 3) {
                String sub = args[0].toLowerCase();
                if (sub.equals("place") || sub.equals("place") || sub.equals("add") || sub.equals("increase") || sub.equals("increase")) {
                    completions.addAll(Arrays.asList("100", "500", "1000", "5000", "10000"));
                } else if (sub.equals("admin") && sender.hasPermission("neweconomy.admin") && (args[1].equalsIgnoreCase("remove") || args[1].equalsIgnoreCase("set"))) {
                    for (Bounty b : this.bountyManager.getActiveBounties()) {
                        if (!b.getTargetName().toLowerCase().startsWith(args[2].toLowerCase())) continue;
                        completions.add(b.getTargetName());
                    }
                }
            }
        }
        return completions.stream().filter(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase())).collect(Collectors.toList());
    }
}
