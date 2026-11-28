/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.CoinflipGame;
import com.neweconomy.plugin.economy.CoinflipManager;
import com.neweconomy.plugin.economy.EconomyManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class CoinflipCommand
implements CommandExecutor,
TabCompleter {
    private final NewEconomyPlugin plugin;
    private final CoinflipManager coinflipManager;
    private final EconomyManager economyManager;

    public CoinflipCommand(NewEconomyPlugin plugin, CoinflipManager coinflipManager) {
        this.plugin = plugin;
        this.coinflipManager = coinflipManager;
        this.economyManager = plugin.getEconomyManager();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player)sender;
        if (args.length == 0) {
            this.showActiveGames(player);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "create": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cUsage: /coinflip create <amount> [heads|tails]");
                    return true;
                }
                this.handleCreateGame(player, args);
                break;
            }
            case "join": 
            case "accept": {
                if (args.length < 2) {
                    player.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cUsage: /coinflip join <code>");
                    return true;
                }
                this.handleJoinGame(player, args[1]);
                break;
            }
            case "cancel": {
                this.handleCancelGame(player);
                break;
            }
            case "list": {
                this.showActiveGames(player);
                break;
            }
            case "stats": {
                this.showStats(player);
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
                    player.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cYou don't have permission!");
                    return true;
                }
                this.handleAdminCommand(player, args);
                break;
            }
            default: {
                this.handleJoinGame(player, args[0]);
            }
        }
        return true;
    }

    private void handleCreateGame(Player player, String[] args) {
        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        }
        catch (NumberFormatException e) {
            player.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cInvalid value! Use numbers only.");
            return;
        }
        if (amount <= 0.0) {
            player.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cThe value must be greater than zero!");
            return;
        }
        CoinflipGame.CoinSide choice = CoinflipGame.CoinSide.HEADS;
        if (args.length >= 3) {
            String choiceStr = args[2].toLowerCase();
            if (choiceStr.equals("tails") || choiceStr.equals("tails") || choiceStr.equals("c")) {
                choice = CoinflipGame.CoinSide.TAILS;
            } else if (choiceStr.equals("heads") || choiceStr.equals("heads") || choiceStr.equals("k")) {
                choice = CoinflipGame.CoinSide.HEADS;
            } else {
                player.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cInvalid choice! Use 'heads' or 'tails'.");
                return;
            }
        }
        this.coinflipManager.createGame(player, amount, choice);
    }

    private void handleJoinGame(Player player, String gameCode) {
        CoinflipGame game = this.coinflipManager.findGameByCode(gameCode);
        if (game == null) {
            for (CoinflipGame g : this.coinflipManager.getActiveGames()) {
                if (!g.getCreatorName().equalsIgnoreCase(gameCode)) continue;
                game = g;
                break;
            }
        }
        if (game == null) {
            player.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cGame not found! Code: \u00a7e" + gameCode);
            return;
        }
        this.coinflipManager.joinGame(player, game);
    }

    private void handleCancelGame(Player player) {
        this.coinflipManager.cancelGame(player);
    }

    private void showActiveGames(Player player) {
        List<CoinflipGame> games = this.coinflipManager.getActiveGames();
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                                    ");
        player.sendMessage("\u00a76\u00a7l           \ud83e\ude99 COINFLIP - BETS");
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                                    ");
        player.sendMessage("");
        if (games.isEmpty()) {
            player.sendMessage("  \u00a77No game available at the moment.");
            player.sendMessage("");
            player.sendMessage("  \u00a7eCreate a game: /coinflip create <amount>");
        } else {
            player.sendMessage("  \u00a77Available games: \u00a7e" + games.size());
            player.sendMessage("  \u00a77Total pool: \u00a7a" + this.economyManager.formatBalance(this.coinflipManager.getTotalActivePool()));
            player.sendMessage("");
            int count = 0;
            for (CoinflipGame game : games) {
                if (count >= 10) {
                    player.sendMessage("  \u00a77... and " + (games.size() - 10) + " more games");
                    break;
                }
                String choiceIcon = game.getCreatorChoice() == CoinflipGame.CoinSide.HEADS ? "\u00a7e\ud83d\udc51" : "\u00a7b\ud83c\udf19";
                player.sendMessage("  " + choiceIcon + " \u00a7f" + game.getCreatorName() + " \u00a77- \u00a7a" + this.economyManager.formatBalance(game.getBetAmount()) + " \u00a77[\u00a7e" + game.getGameCode() + "\u00a77]");
                ++count;
            }
        }
        player.sendMessage("");
        player.sendMessage("  \u00a7e/coinflip create <amount> \u00a77- Create game");
        player.sendMessage("  \u00a7e/coinflip join <code> \u00a77- Join game");
        player.sendMessage("\u00a78\u00a7m                                                    ");
    }

    private void showStats(Player player) {
        CoinflipManager.CoinflipStats stats = this.coinflipManager.getPlayerStats(player.getUniqueId());
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a76\u00a7l       \ud83d\udcca YOUR STATISTICS");
        player.sendMessage("");
        if (stats.getGamesPlayed() == 0) {
            player.sendMessage("  \u00a77You haven't played coinflip yet.");
            player.sendMessage("");
            player.sendMessage("  \u00a7eCreate or join a game to get started!");
        } else {
            player.sendMessage("  \u00a77Total games: \u00a7f" + stats.getGamesPlayed());
            player.sendMessage("  \u00a77Wins: \u00a7a" + stats.getWins() + " \u00a77(" + String.format("%.1f", stats.getWinRate()) + "%)");
            player.sendMessage("  \u00a77Losses: \u00a7c" + stats.getLosses());
            player.sendMessage("");
            double netProfit = stats.getNetProfit();
            if (netProfit >= 0.0) {
                player.sendMessage("  \u00a77Total profit: \u00a7a+" + this.economyManager.formatBalance(netProfit));
            } else {
                player.sendMessage("  \u00a77Total loss: \u00a7c" + this.economyManager.formatBalance(netProfit));
            }
            player.sendMessage("");
            player.sendMessage("  \u00a77Longest winning streak: \u00a7a" + stats.getBestWinStreak());
            player.sendMessage("  \u00a77Longest losing streak: \u00a7c" + stats.getWorstLossStreak());
            if (stats.getCurrentWinStreak() > 0) {
                player.sendMessage("  \u00a77Current streak: \u00a7a" + stats.getCurrentWinStreak() + " wins");
            } else if (stats.getCurrentLossStreak() > 0) {
                player.sendMessage("  \u00a77Current streak: \u00a7c" + stats.getCurrentLossStreak() + " losses");
            }
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showHistory(Player player) {
        List<CoinflipGame> history = this.coinflipManager.getPlayerGameHistory(player.getUniqueId());
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a76\u00a7l       \ud83d\udcdc YOUR HISTORY");
        player.sendMessage("");
        if (history.isEmpty()) {
            player.sendMessage("  \u00a77You haven't played coinflip yet.");
        } else {
            int count = 0;
            for (int i = history.size() - 1; i >= 0 && count < 10; ++count, --i) {
                String resultText;
                String opponent;
                String resultIcon;
                CoinflipGame game = history.get(i);
                if (game.isWinner(player.getUniqueId())) {
                    resultIcon = "\u00a7a\u2713";
                    opponent = game.getLoserName();
                    resultText = "\u00a7a+" + this.economyManager.formatBalance(game.getBetAmount());
                } else {
                    resultIcon = "\u00a7c\u2717";
                    opponent = game.getWinnerName();
                    resultText = "\u00a7c-" + this.economyManager.formatBalance(game.getBetAmount());
                }
                String coinResult = game.getResult() == CoinflipGame.CoinSide.HEADS ? "\u00a7e\ud83d\udc51" : "\u00a7b\ud83c\udf19";
                player.sendMessage("  " + resultIcon + " vs \u00a7f" + opponent + " " + coinResult + " " + resultText);
            }
            if (history.size() > 10) {
                player.sendMessage("  \u00a77... and " + (history.size() - 10) + " more games");
            }
        }
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void showHelp(Player player) {
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a76\u00a7l        \ud83e\ude99 COINFLIP COMMANDS");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/coinflip \u00a77- View available games");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/coinflip create <amount> [heads|tails]");
        player.sendMessage("    \u00a78\u2192 \u00a77Create a new betting game");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/coinflip join <code>");
        player.sendMessage("    \u00a78\u2192 \u00a77Join an existing game");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/coinflip cancel");
        player.sendMessage("    \u00a78\u2192 \u00a77Cancel your active game");
        player.sendMessage("");
        player.sendMessage("  \u00a7e/coinflip stats \u00a77- View your statistics");
        player.sendMessage("  \u00a7e/coinflip history \u00a77- View history");
        player.sendMessage("");
        player.sendMessage("  \u00a77Minimum bet: \u00a7e" + this.economyManager.formatBalance(this.coinflipManager.getMinBet()));
        player.sendMessage("  \u00a77Maximum bet: \u00a7e" + this.economyManager.formatBalance(this.coinflipManager.getMaxBet()));
        player.sendMessage("  \u00a77House fee: \u00a7c" + this.coinflipManager.getHouseFee() + "%");
        player.sendMessage("");
        player.sendMessage("  \u00a7e\ud83d\udc51 \u00a77= Heads  |  \u00a7b\ud83c\udf19 \u00a77= Tails");
        player.sendMessage("\u00a78\u00a7m                                           ");
    }

    private void handleAdminCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("\u00a7c\u00a7l[Coinflip Admin] \u00a7cUsage:");
            player.sendMessage("\u00a7c  /coinflip admin cancel <code> \u00a77- Cancel game");
            player.sendMessage("\u00a7c  /coinflip admin clear \u00a77- Cancel all games");
            player.sendMessage("\u00a7c  /coinflip admin info \u00a77- View statistics");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "cancel": {
                if (args.length < 3) {
                    player.sendMessage("\u00a7c\u00a7l[Coinflip Admin] \u00a7cUsage: /coinflip admin cancel <code>");
                    return;
                }
                CoinflipGame game = this.coinflipManager.findGameByCode(args[2]);
                if (game != null) {
                    this.coinflipManager.adminCancelGame(game.getGameId());
                    player.sendMessage("\u00a7a\u00a7l[Coinflip Admin] \u00a7aGame cancelled!");
                    break;
                }
                player.sendMessage("\u00a7c\u00a7l[Coinflip Admin] \u00a7cGame not found!");
                break;
            }
            case "clear": {
                this.coinflipManager.adminCancelAllGames();
                player.sendMessage("\u00a7a\u00a7l[Coinflip Admin] \u00a7aAll games have been cancelled!");
                break;
            }
            case "info": 
            case "stats": {
                player.sendMessage("");
                player.sendMessage("\u00a7a\u00a7l[Coinflip Admin] \u00a7aStatistics:");
                player.sendMessage("\u00a77  Active games: \u00a7e" + this.coinflipManager.getActiveGameCount());
                player.sendMessage("\u00a77  Total pool: \u00a7a" + this.economyManager.formatBalance(this.coinflipManager.getTotalActivePool()));
                player.sendMessage("\u00a77  History: \u00a7f" + this.coinflipManager.getGameHistory().size() + " games");
                break;
            }
            default: {
                player.sendMessage("\u00a7c\u00a7l[Coinflip Admin] \u00a7cInvalid subcommand!");
            }
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions;
        block11: {
            block12: {
                String sub;
                block14: {
                    block13: {
                        block10: {
                            completions = new ArrayList<String>();
                            if (args.length != 1) break block10;
                            List<String> subcommands = Arrays.asList("create", "join", "cancel", "list", "stats", "history", "help");
                            if (sender.hasPermission("neweconomy.admin")) {
                                subcommands = new ArrayList<String>(subcommands);
                                subcommands.add("admin");
                            }
                            for (String sub2 : subcommands) {
                                if (!sub2.toLowerCase().startsWith(args[0].toLowerCase())) continue;
                                completions.add(sub2);
                            }
                            for (CoinflipGame game : this.coinflipManager.getActiveGames()) {
                                if (!game.getGameCode().toLowerCase().startsWith(args[0].toLowerCase())) continue;
                                completions.add(game.getGameCode());
                            }
                            break block11;
                        }
                        if (args.length != 2) break block12;
                        sub = args[0].toLowerCase();
                        if (!sub.equals("create") && !sub.equals("create") && !sub.equals("create")) break block13;
                        completions.addAll(Arrays.asList("10", "50", "100", "500", "1000", "5000"));
                        break block11;
                    }
                    if (!sub.equals("join") && !sub.equals("join") && !sub.equals("accept")) break block14;
                    for (CoinflipGame game : this.coinflipManager.getActiveGames()) {
                        if (game.getGameCode().toLowerCase().startsWith(args[1].toLowerCase())) {
                            completions.add(game.getGameCode());
                        }
                        if (!game.getCreatorName().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                        completions.add(game.getCreatorName());
                    }
                    break block11;
                }
                if (!sub.equals("admin") || !sender.hasPermission("neweconomy.admin")) break block11;
                completions.addAll(Arrays.asList("cancel", "clear", "info"));
                break block11;
            }
            if (args.length == 3) {
                String sub = args[0].toLowerCase();
                if (sub.equals("create") || sub.equals("create") || sub.equals("create")) {
                    completions.addAll(Arrays.asList("heads", "tails"));
                } else if (sub.equals("admin") && args[1].equalsIgnoreCase("cancel")) {
                    for (CoinflipGame game : this.coinflipManager.getActiveGames()) {
                        if (!game.getGameCode().toLowerCase().startsWith(args[2].toLowerCase())) continue;
                        completions.add(game.getGameCode());
                    }
                }
            }
        }
        return completions.stream().filter(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase())).collect(Collectors.toList());
    }
}
