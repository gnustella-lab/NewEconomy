/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.LotteryTicket;
import com.neweconomy.plugin.economy.EconomyManager;
import com.neweconomy.plugin.economy.LotteryManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class LotteryCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;
    private final LotteryManager lotteryManager;
    private final EconomyManager economyManager;

    public LotteryCommand(NewEconomyPlugin plugin, LotteryManager lotteryManager) {
        this.plugin = plugin;
        this.lotteryManager = lotteryManager;
        this.economyManager = plugin.getEconomyManager();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player)sender;
        if (args.length == 0) {
            this.showLotteryInfo(player);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "buy": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cUsage: /lottery buy <random|numbers>");
                    player.sendMessage("\u00a77Example: /lottery buy random");
                    player.sendMessage("\u00a77Example: /lottery buy 1 5 12 18 25");
                    return true;
                }
                this.handleBuyTicket(player, args);
                break;
            }
            case "random": {
                this.handleBuyRandom(player);
                break;
            }
            case "tickets": {
                this.showPlayerTickets(player);
                break;
            }
            case "info": {
                this.showLotteryInfo(player);
                break;
            }
            case "history": {
                this.showHistory(player);
                break;
            }
            case "rules": {
                this.showRules(player);
                break;
            }
            case "admin": {
                if (!player.hasPermission("neweconomy.admin")) {
                    player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cYou don't have permission!");
                    return true;
                }
                this.handleAdminCommand(player, args);
                break;
            }
            default: {
                this.showHelp(player);
            }
        }
        return true;
    }

    private void showLotteryInfo(Player player) {
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                                    ");
        player.sendMessage("\u00a76\u00a7l           \ud83c\udfb0 SERVER LOTTERY");
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                                    ");
        player.sendMessage("");
        player.sendMessage("  \u00a77Current round: \u00a7e#" + this.lotteryManager.getCurrentRound());
        player.sendMessage("  \u00a77Jackpot: \u00a7a\u00a7l" + this.economyManager.formatBalance(this.lotteryManager.getCurrentJackpot()));
        player.sendMessage("  \u00a77Next draw: \u00a7e" + this.lotteryManager.getTimeUntilDraw());
        player.sendMessage("  \u00a77Tickets sold: \u00a7f" + this.lotteryManager.getCurrentRoundTicketCount());
        player.sendMessage("");
        player.sendMessage("  \u00a77Ticket price: \u00a7e" + this.economyManager.formatBalance(this.lotteryManager.getTicketPrice()));
        player.sendMessage("  \u00a77Numbers per ticket: \u00a7f" + this.lotteryManager.getNumbersPerTicket());
        player.sendMessage("  \u00a77Numbers from 1 to \u00a7f" + this.lotteryManager.getMaxNumber());
        player.sendMessage("");
        int[] lastWinning = this.lotteryManager.getLastWinningNumbers();
        if (lastWinning != null) {
            player.sendMessage("  \u00a77Last result: \u00a7e" + this.lotteryManager.formatNumbers(lastWinning));
        }
        player.sendMessage("");
        player.sendMessage("  \u00a7e/lottery buy random \u00a77- Buy ticket");
        player.sendMessage("  \u00a7e/lottery tickets \u00a77- View your tickets");
        player.sendMessage("\u00a78\u00a7m                                                    ");
    }

    private void handleBuyTicket(Player player, String[] args) {
        int i;
        if (args[1].equalsIgnoreCase("random") || args[1].equalsIgnoreCase("random")) {
            this.handleBuyRandom(player);
            return;
        }
        int numbersPerTicket = this.lotteryManager.getNumbersPerTicket();
        int maxNumber = this.lotteryManager.getMaxNumber();
        if (args.length < numbersPerTicket + 1) {
            player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cYou must choose " + numbersPerTicket + " numbers!");
            player.sendMessage("\u00a77Example: /lottery buy 1 5 12 18 25");
            return;
        }
        int[] numbers = new int[numbersPerTicket];
        try {
            for (i = 0; i < numbersPerTicket; ++i) {
                numbers[i] = Integer.parseInt(args[i + 1]);
                if (numbers[i] >= 1 && numbers[i] <= maxNumber) continue;
                player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cNumbers must be between 1 and " + maxNumber + "!");
                return;
            }
        }
        catch (NumberFormatException e) {
            player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cInvalid numbers! Use numbers only.");
            return;
        }
        for (i = 0; i < numbers.length; ++i) {
            for (int j = i + 1; j < numbers.length; ++j) {
                if (numbers[i] != numbers[j]) continue;
                player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cYou cannot repeat numbers!");
                return;
            }
        }
        if (!this.economyManager.hasBalance((OfflinePlayer)player, this.lotteryManager.getTicketPrice())) {
            player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cYou don't have enough balance!");
            player.sendMessage("\u00a77Price: \u00a7e" + this.economyManager.formatBalance(this.lotteryManager.getTicketPrice()));
            return;
        }
        LotteryTicket ticket = this.lotteryManager.buyTicket(player, numbers);
        if (ticket == null) {
            player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cCould not purchase the ticket!");
            player.sendMessage("\u00a77Make sure you have not reached the ticket limit.");
            return;
        }
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7a\u00a7l   \u2713 TICKET PURCHASED SUCCESSFULLY");
        player.sendMessage("");
        player.sendMessage("  \u00a77Your numbers: \u00a7e" + ticket.getNumbersAsString());
        player.sendMessage("  \u00a77Round: \u00a7f#" + ticket.getLotteryRound());
        player.sendMessage("  \u00a77Price: \u00a7c" + this.economyManager.formatBalance(ticket.getTicketPrice()));
        player.sendMessage("");
        player.sendMessage("  \u00a77Current jackpot: \u00a7a" + this.economyManager.formatBalance(this.lotteryManager.getCurrentJackpot()));
        player.sendMessage("  \u00a77Next draw: \u00a7e" + this.lotteryManager.getTimeUntilDraw());
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void handleBuyRandom(Player player) {
        if (!this.economyManager.hasBalance((OfflinePlayer)player, this.lotteryManager.getTicketPrice())) {
            player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cYou don't have enough balance!");
            player.sendMessage("\u00a77Price: \u00a7e" + this.economyManager.formatBalance(this.lotteryManager.getTicketPrice()));
            return;
        }
        LotteryTicket ticket = this.lotteryManager.buyRandomTicket(player);
        if (ticket == null) {
            player.sendMessage("\u00a7c\u00a7l[Lottery] \u00a7cCould not purchase the ticket!");
            player.sendMessage("\u00a77Make sure you have not reached the ticket limit.");
            return;
        }
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7a\u00a7l   \u2713 RANDOM TICKET PURCHASED");
        player.sendMessage("");
        player.sendMessage("  \u00a77Your numbers: \u00a7e\u00a7l" + ticket.getNumbersAsString());
        player.sendMessage("  \u00a77Round: \u00a7f#" + ticket.getLotteryRound());
        player.sendMessage("  \u00a77Price: \u00a7c" + this.economyManager.formatBalance(ticket.getTicketPrice()));
        player.sendMessage("");
        player.sendMessage("  \u00a77Current jackpot: \u00a7a" + this.economyManager.formatBalance(this.lotteryManager.getCurrentJackpot()));
        player.sendMessage("  \u00a77Next draw: \u00a7e" + this.lotteryManager.getTimeUntilDraw());
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showPlayerTickets(Player player) {
        List<LotteryTicket> tickets = this.lotteryManager.getPlayerCurrentRoundTickets(player.getUniqueId());
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a76\u00a7l        \ud83c\udfab YOUR TICKETS");
        player.sendMessage("");
        if (tickets.isEmpty()) {
            player.sendMessage("  \u00a77You have no tickets for this round.");
            player.sendMessage("");
            player.sendMessage("  \u00a7eUse /lottery buy random");
        } else {
            player.sendMessage("  \u00a77Current round: \u00a7e#" + this.lotteryManager.getCurrentRound());
            player.sendMessage("");
            int count = 1;
            for (LotteryTicket ticket : tickets) {
                player.sendMessage("  \u00a77Ticket #" + count + ": \u00a7e" + ticket.getNumbersAsString());
                ++count;
            }
            player.sendMessage("");
            player.sendMessage("  \u00a77Total tickets: \u00a7f" + tickets.size() + "/" + this.lotteryManager.getMaxTicketsPerPlayer());
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showHistory(Player player) {
        List<int[]> history = this.lotteryManager.getWinningHistory();
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a76\u00a7l     \ud83d\udcdc RESULT HISTORY");
        player.sendMessage("");
        if (history.isEmpty()) {
            player.sendMessage("  \u00a77No draw has been held yet.");
        } else {
            int roundNum = this.lotteryManager.getCurrentRound() - history.size();
            for (int i = 0; i < Math.min(10, history.size()); ++i) {
                int[] winning = history.get(history.size() - 1 - i);
                player.sendMessage("  \u00a77Round #" + (this.lotteryManager.getCurrentRound() - 1 - i) + ": \u00a7e" + this.lotteryManager.formatNumbers(winning));
            }
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showRules(Player player) {
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a76\u00a7l         \ud83d\udccb LOTTERY RULES");
        player.sendMessage("");
        player.sendMessage("  \u00a7e1. \u00a7fBuy tickets by choosing " + this.lotteryManager.getNumbersPerTicket() + " numbers");
        player.sendMessage("     \u00a77from 1 to " + this.lotteryManager.getMaxNumber());
        player.sendMessage("");
        player.sendMessage("  \u00a7e2. \u00a7fMaximum of " + this.lotteryManager.getMaxTicketsPerPlayer() + " tickets per round");
        player.sendMessage("");
        player.sendMessage("  \u00a7e3. \u00a7fThe draw happens automatically");
        player.sendMessage("");
        player.sendMessage("  \u00a7e4. \u00a7fPrizes:");
        player.sendMessage("     \u00a7a\u2022 " + this.lotteryManager.getNumbersPerTicket() + " matches: \u00a76Jackpot!");
        player.sendMessage("     \u00a7a\u2022 " + (this.lotteryManager.getNumbersPerTicket() - 1) + " matches: \u00a7e25% of the jackpot");
        player.sendMessage("     \u00a7a\u2022 " + (this.lotteryManager.getNumbersPerTicket() - 2) + " matches: \u00a7e10% of the jackpot");
        player.sendMessage("");
        player.sendMessage("  \u00a7e5. \u00a7fIf nobody wins, the jackpot accumulates!");
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showHelp(Player player) {
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a76\u00a7l        \ud83c\udfb0 LOTTERY COMMANDS");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/lottery \u00a77- View lottery information");
        player.sendMessage("  \u00a7e/lottery buy random \u00a77- Random ticket");
        player.sendMessage("  \u00a7e/lottery buy <n1> <n2>... \u00a77- Choose numbers");
        player.sendMessage("  \u00a7e/lottery tickets \u00a77- View your tickets");
        player.sendMessage("  \u00a7e/lottery history \u00a77- View previous results");
        player.sendMessage("  \u00a7e/lottery rules \u00a77- View rules");
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void handleAdminCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("\u00a7c\u00a7l[Lottery Admin] \u00a7cUsage:");
            player.sendMessage("\u00a7c  /lottery admin draw \u00a77- Force draw");
            player.sendMessage("\u00a7c  /lottery admin jackpot <amount> \u00a77- Set jackpot");
            player.sendMessage("\u00a7c  /lottery admin add <amount> \u00a77- Add to jackpot");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "sorteio": 
            case "draw": {
                this.lotteryManager.forceDraw();
                player.sendMessage("\u00a7a\u00a7l[Lottery Admin] \u00a7aDraw forced!");
                break;
            }
            case "jackpot": 
            case "setjackpot": {
                if (args.length < 3) {
                    player.sendMessage("\u00a7c\u00a7l[Lottery Admin] \u00a7cUsage: /lottery admin jackpot <amount>");
                    return;
                }
                try {
                    double amount = Double.parseDouble(args[2]);
                    this.lotteryManager.setJackpot(amount);
                    player.sendMessage("\u00a7a\u00a7l[Lottery Admin] \u00a7aJackpot set to \u00a7e" + this.economyManager.formatBalance(amount));
                }
                catch (NumberFormatException e) {
                    player.sendMessage("\u00a7c\u00a7l[Lottery Admin] \u00a7cInvalid value!");
                }
                break;
            }
            case "adicionar": 
            case "add": {
                if (args.length < 3) {
                    player.sendMessage("\u00a7c\u00a7l[Lottery Admin] \u00a7cUsage: /lottery admin add <amount>");
                    return;
                }
                try {
                    double amount = Double.parseDouble(args[2]);
                    this.lotteryManager.addToJackpot(amount);
                    player.sendMessage("\u00a7a\u00a7l[Lottery Admin] \u00a7aAdded \u00a7e" + this.economyManager.formatBalance(amount) + " \u00a7ato the jackpot");
                    player.sendMessage("\u00a77New jackpot: \u00a7e" + this.economyManager.formatBalance(this.lotteryManager.getCurrentJackpot()));
                }
                catch (NumberFormatException e) {
                    player.sendMessage("\u00a7c\u00a7l[Lottery Admin] \u00a7cInvalid value!");
                }
                break;
            }
            default: {
                player.sendMessage("\u00a7c\u00a7l[Lottery Admin] \u00a7cInvalid subcommand!");
            }
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            List<String> subcommands = Arrays.asList("buy", "random", "tickets", "info", "history", "rules");
            if (sender.hasPermission("neweconomy.admin")) {
                subcommands = new ArrayList<String>(subcommands);
                subcommands.add("admin");
            }
            for (String sub : subcommands) {
                if (!sub.toLowerCase().startsWith(args[0].toLowerCase())) continue;
                completions.add(sub);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("buy")) {
            completions.add("random");
            for (int i = 1; i <= Math.min(10, this.lotteryManager.getMaxNumber()); ++i) {
                completions.add(String.valueOf(i));
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("admin")) {
            completions.addAll(Arrays.asList("sorteio", "jackpot", "adicionar"));
        }
        return completions.stream().filter(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase())).collect(Collectors.toList());
    }
}
