/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.PaymentRequest;
import com.neweconomy.plugin.data.PlayerAccount;
import com.neweconomy.plugin.economy.EconomyManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class RequestCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;
    private final EconomyManager economyManager;
    private final Map<UUID, List<PaymentRequest>> pendingRequests;

    public RequestCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.economyManager = plugin.getEconomyManager();
        this.pendingRequests = new HashMap<UUID, List<PaymentRequest>>();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player)sender;
        if (args.length == 0) {
            this.showPendingRequests(player);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "create": {
                if (args.length < 3) {
                    player.sendMessage("\u00a7c\u2716 Use: /request create <player> <amount> [reason]");
                    return true;
                }
                String targetName = args[1];
                String amountStr = args[2];
                String reason = args.length > 3 ? String.join((CharSequence)" ", Arrays.copyOfRange(args, 3, args.length)) : "No reason specified";
                this.handleCreateRequest(player, targetName, amountStr, reason);
                break;
            }
            case "accept": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u2716 Use: /request accept <player>");
                    return true;
                }
                this.handleAcceptRequest(player, args[1]);
                break;
            }
            case "deny": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u2716 Use: /request deny <player>");
                    return true;
                }
                this.handleDenyRequest(player, args[1]);
                break;
            }
            case "list": {
                this.showPendingRequests(player);
                break;
            }
            default: {
                player.sendMessage("\u00a7c\u2716 Invalid subcommand!");
                player.sendMessage("\u00a7e\u26a1 Use: /request [create|accept|deny|list]");
            }
        }
        return true;
    }

    private void handleCreateRequest(Player requester, String targetName, String amountStr, String reason) {
        Player target = Bukkit.getPlayer((String)targetName);
        if (target == null) {
            requester.sendMessage("\u00a7c\u2716 Player not found or offline!");
        } else if (target.getUniqueId().equals(requester.getUniqueId())) {
            requester.sendMessage("\u00a7c\u2716 You cannot request payment from yourself!");
        } else {
            try {
                double amount = Double.parseDouble(amountStr);
                if (amount <= 0.0) {
                    requester.sendMessage("\u00a7c\u2716 The value must be greater than zero!");
                    return;
                }
                PaymentRequest request = new PaymentRequest(requester.getUniqueId(), target.getUniqueId(), amount, reason);
                this.pendingRequests.computeIfAbsent(target.getUniqueId(), k -> new ArrayList()).add(request);
                requester.sendMessage("\u00a78\u00a7m                                           ");
                requester.sendMessage("\u00a7a\u00a7l\u2713 REQUEST SENT");
                requester.sendMessage("");
                requester.sendMessage("  \u00a77To: \u00a7e" + target.getName());
                String var10001 = this.economyManager.formatBalance(amount);
                requester.sendMessage("  \u00a77Amount: \u00a7a" + var10001);
                requester.sendMessage("  \u00a77Reason: \u00a7f" + reason);
                requester.sendMessage("\u00a78\u00a7m                                           ");
                target.sendMessage("\u00a78\u00a7m                                           ");
                target.sendMessage("\u00a7e\u00a7l\u26a1 NEW PAYMENT REQUEST");
                target.sendMessage("");
                target.sendMessage("  \u00a77From: \u00a7e" + requester.getName());
                var10001 = this.economyManager.formatBalance(amount);
                target.sendMessage("  \u00a77Amount: \u00a7a" + var10001);
                target.sendMessage("  \u00a77Reason: \u00a7f" + reason);
                target.sendMessage("");
                LegacyComponentSerializer serializer = LegacyComponentSerializer.legacySection();
                Component acceptButton = serializer.deserialize("  \u00a7a\u00a7l[ACCEPT]")
                    .clickEvent(ClickEvent.runCommand("/request accept " + requester.getName()))
                    .hoverEvent(HoverEvent.showText(serializer.deserialize("\u00a7aClick to accept")));
                Component denyButton = serializer.deserialize(" \u00a7c\u00a7l[DECLINE]")
                    .clickEvent(ClickEvent.runCommand("/request deny " + requester.getName()))
                    .hoverEvent(HoverEvent.showText(serializer.deserialize("\u00a7cClick to decline")));
                target.sendMessage(acceptButton.append(denyButton));
                target.sendMessage("\u00a78\u00a7m                                           ");
                target.sendActionBar("\u00a7e\u26a1 New request for " + requester.getName());
            }
            catch (NumberFormatException var11) {
                requester.sendMessage("\u00a7c\u2716 Invalid value! Use numbers only.");
            }
        }
    }

    private void handleAcceptRequest(Player player, String requesterName) {
        Player requester = Bukkit.getPlayer((String)requesterName);
        if (requester == null) {
            player.sendMessage("\u00a7c\u2716 Player not found or offline!");
        } else {
            List<PaymentRequest> requests = this.pendingRequests.get(player.getUniqueId());
            if (requests != null && !requests.isEmpty()) {
                PaymentRequest request = requests.stream().filter(r -> r.getRequesterId().equals(requester.getUniqueId()) && r.isActive()).findFirst().orElse(null);
                if (request == null) {
                    player.sendMessage("\u00a7c\u2716 Request not found or expired!");
                } else {
                    PlayerAccount account = this.economyManager.getOrCreateAccount((OfflinePlayer)player);
                    if (!account.hasBalance(request.getAmount())) {
                        player.sendMessage("\u00a7c\u2716 You don't have enough balance!");
                        EconomyManager var10001 = this.economyManager;
                        player.sendMessage("\u00a77Available balance: \u00a7e" + var10001.formatBalance(account.getBalance()));
                    } else if (this.economyManager.transferBalance((OfflinePlayer)player, (OfflinePlayer)requester, request.getAmount())) {
                        request.setAccepted(true);
                        requests.remove(request);
                        player.sendMessage("\u00a78\u00a7m                                           ");
                        player.sendMessage("\u00a7a\u00a7l\u2713 PAYMENT COMPLETED");
                        player.sendMessage("");
                        player.sendMessage("  \u00a77To: \u00a7e" + requester.getName());
                        EconomyManager var10001 = this.economyManager;
                        player.sendMessage("  \u00a77Amount: \u00a7a" + var10001.formatBalance(request.getAmount()));
                        player.sendMessage("\u00a78\u00a7m                                           ");
                        requester.sendMessage("\u00a78\u00a7m                                           ");
                        requester.sendMessage("\u00a7a\u00a7l\u2713 PAYMENT RECEIVED");
                        requester.sendMessage("");
                        requester.sendMessage("  \u00a77From: \u00a7e" + player.getName());
                        var10001 = this.economyManager;
                        requester.sendMessage("  \u00a77Amount: \u00a7a" + var10001.formatBalance(request.getAmount()));
                        requester.sendMessage("\u00a78\u00a7m                                           ");
                        String var7 = this.economyManager.formatBalance(request.getAmount());
                        player.sendActionBar("\u00a7a\u2713 Paid " + var7 + " to " + requester.getName());
                        var7 = this.economyManager.formatBalance(request.getAmount());
                        requester.sendActionBar("\u00a7a\u2713 Received " + var7 + " from " + player.getName());
                    }
                }
            } else {
                player.sendMessage("\u00a7c\u2716 You don't have any pending requests!");
            }
        }
    }

    private void handleDenyRequest(Player player, String requesterName) {
        Player requester = Bukkit.getPlayer((String)requesterName);
        if (requester == null) {
            player.sendMessage("\u00a7c\u2716 Player not found or offline!");
        } else {
            List<PaymentRequest> requests = this.pendingRequests.get(player.getUniqueId());
            if (requests != null && !requests.isEmpty()) {
                PaymentRequest request = requests.stream().filter(r -> r.getRequesterId().equals(requester.getUniqueId()) && r.isActive()).findFirst().orElse(null);
                if (request == null) {
                    player.sendMessage("\u00a7c\u2716 Request not found or expired!");
                } else {
                    request.setCancelled(true);
                    requests.remove(request);
                    player.sendMessage("\u00a7c\u2716 Request declined!");
                    requester.sendMessage("\u00a7c\u2716 " + player.getName() + " declined your payment request.");
                }
            } else {
                player.sendMessage("\u00a7c\u2716 You don't have any pending requests!");
            }
        }
    }

    private void showPendingRequests(Player player) {
        List<PaymentRequest> requests = this.pendingRequests.get(player.getUniqueId());
        if (requests != null && !requests.isEmpty()) {
            requests.removeIf(PaymentRequest::isExpired);
            player.sendMessage("\u00a78\u00a7m                                           ");
            player.sendMessage("\u00a7e\u00a7l    \ud83d\udccb PAYMENT REQUESTS");
            player.sendMessage("");
            for (PaymentRequest request : requests) {
                if (!request.isActive()) continue;
                OfflinePlayer requester = Bukkit.getOfflinePlayer((UUID)request.getRequesterId());
                player.sendMessage("  \u00a77From: \u00a7e" + requester.getName());
                EconomyManager var10001 = this.economyManager;
                player.sendMessage("  \u00a77Amount: \u00a7a" + var10001.formatBalance(request.getAmount()));
                player.sendMessage("  \u00a77Reason: \u00a7f" + request.getReason());
                player.sendMessage("");
            }
            player.sendMessage("  \u00a7e/request accept <player>");
            player.sendMessage("  \u00a7e/request deny <player>");
            player.sendMessage("\u00a78\u00a7m                                           ");
        } else {
            player.sendMessage("\u00a78\u00a7m                                           ");
            player.sendMessage("\u00a7e\u00a7l    \ud83d\udccb PAYMENT REQUESTS");
            player.sendMessage("");
            player.sendMessage("  \u00a77You have no pending requests");
            player.sendMessage("\u00a78\u00a7m                                           ");
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            completions.addAll(Arrays.asList("create", "accept", "deny", "list"));
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("create") || args[0].equalsIgnoreCase("accept") || args[0].equalsIgnoreCase("deny"))) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
        }
        return completions;
    }
}
