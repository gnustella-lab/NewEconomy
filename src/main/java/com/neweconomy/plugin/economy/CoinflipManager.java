/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.economy;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.CoinflipGame;
import com.neweconomy.plugin.economy.EconomyManager;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.json.JSONArray;
import org.json.JSONObject;

public class CoinflipManager {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final EconomyManager economyManager;
    private final File coinflipFile;
    private final Map<UUID, CoinflipGame> activeGames;
    private final Map<UUID, UUID> playerGames;
    private final List<CoinflipGame> gameHistory;
    private final Map<UUID, CoinflipStats> playerStats;
    private BukkitTask expirationTask;
    private final double minBet;
    private final double maxBet;
    private final double houseFee;
    private final long gameExpirationMinutes;
    private final boolean announceGames;
    private final boolean announceWins;

    public CoinflipManager(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.economyManager = plugin.getEconomyManager();
        this.coinflipFile = new File(plugin.getDataFolder(), "coinflip.json");
        this.activeGames = new ConcurrentHashMap<UUID, CoinflipGame>();
        this.playerGames = new ConcurrentHashMap<UUID, UUID>();
        this.gameHistory = Collections.synchronizedList(new ArrayList());
        this.playerStats = new ConcurrentHashMap<UUID, CoinflipStats>();
        this.minBet = plugin.getConfig().getDouble("coinflip.min-bet", 10.0);
        this.maxBet = plugin.getConfig().getDouble("coinflip.max-bet", 50000.0);
        this.houseFee = plugin.getConfig().getDouble("coinflip.house-fee-percent", 5.0);
        this.gameExpirationMinutes = plugin.getConfig().getLong("coinflip.expiration-minutes", 30L);
        this.announceGames = plugin.getConfig().getBoolean("coinflip.announce-new-games", true);
        this.announceWins = plugin.getConfig().getBoolean("coinflip.announce-wins", true);
        this.loadData();
        this.startExpirationChecker();
        this.logger.info("\u00a7a[Coinflip] Betting system initialized!");
    }

    private void startExpirationChecker() {
        this.expirationTask = Bukkit.getScheduler().runTaskTimerAsynchronously((Plugin)this.plugin, () -> {
            CoinflipGame game;
            ArrayList<UUID> toExpire = new ArrayList<UUID>();
            for (Map.Entry<UUID, CoinflipGame> entry : this.activeGames.entrySet()) {
                game = entry.getValue();
                if (!game.shouldExpire(this.gameExpirationMinutes)) continue;
                toExpire.add(entry.getKey());
            }
            for (UUID gameId : toExpire) {
                game = this.activeGames.get(gameId);
                if (game == null) continue;
                this.expireGame(game);
            }
            if (!toExpire.isEmpty()) {
                this.saveDataAsync();
            }
        }, 1200L, 1200L);
    }

    public CoinflipGame createGame(Player creator, double betAmount, CoinflipGame.CoinSide choice) {
        if (betAmount < this.minBet) {
            creator.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cThe minimum bet is " + this.economyManager.formatBalance(this.minBet));
            return null;
        }
        if (betAmount > this.maxBet) {
            creator.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cThe maximum bet is " + this.economyManager.formatBalance(this.maxBet));
            return null;
        }
        if (this.playerGames.containsKey(creator.getUniqueId())) {
            creator.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cYou already have an active game! Cancel it first.");
            return null;
        }
        if (!this.economyManager.hasBalance((OfflinePlayer)creator, betAmount)) {
            creator.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cYou don't have enough balance!");
            return null;
        }
        this.economyManager.removeBalance((OfflinePlayer)creator, betAmount);
        CoinflipGame game = new CoinflipGame(creator.getUniqueId(), creator.getName(), betAmount, choice);
        this.activeGames.put(game.getGameId(), game);
        this.playerGames.put(creator.getUniqueId(), game.getGameId());
        creator.sendMessage("");
        creator.sendMessage("\u00a78\u00a7m                                           ");
        creator.sendMessage("\u00a76\u00a7l   \ud83e\ude99 COINFLIP GAME CREATED");
        creator.sendMessage("");
        creator.sendMessage("  \u00a77Bet: \u00a7e" + this.economyManager.formatBalance(betAmount));
        creator.sendMessage("  \u00a77Your choice: \u00a7f" + choice.getDisplayName());
        creator.sendMessage("  \u00a77Code: \u00a7e" + game.getGameCode());
        creator.sendMessage("");
        creator.sendMessage("  \u00a77Waiting for opponent...");
        creator.sendMessage("  \u00a7eUse /coinflip cancel \u00a77to cancel");
        creator.sendMessage("\u00a78\u00a7m                                           ");
        if (this.announceGames) {
            Bukkit.broadcastMessage((String)("\u00a76\u00a7l[Coinflip] \u00a7f" + creator.getName() + " \u00a7ecreated a game for \u00a7a" + this.economyManager.formatBalance(betAmount) + "\u00a7e! Use \u00a7f/coinflip join " + game.getGameCode() + " \u00a7eto join!"));
        }
        this.saveDataAsync();
        return game;
    }

    public boolean joinGame(Player opponent, String gameCode) {
        CoinflipGame game = this.findGameByCode(gameCode);
        if (game == null) {
            opponent.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cGame not found! Code: \u00a7e" + gameCode);
            return false;
        }
        return this.joinGame(opponent, game);
    }

    public boolean joinGame(Player opponent, CoinflipGame game) {
        if (!game.canJoin()) {
            opponent.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cThis game is no longer available!");
            return false;
        }
        if (game.isCreator(opponent.getUniqueId())) {
            opponent.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cYou cannot join your own game!");
            return false;
        }
        if (!this.economyManager.hasBalance((OfflinePlayer)opponent, game.getBetAmount())) {
            opponent.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cYou don't have enough balance!");
            opponent.sendMessage("\u00a77Required: \u00a7e" + this.economyManager.formatBalance(game.getBetAmount()));
            return false;
        }
        this.economyManager.removeBalance((OfflinePlayer)opponent, game.getBetAmount());
        game.join(opponent.getUniqueId(), opponent.getName());
        this.performFlip(game);
        return true;
    }

    private void performFlip(CoinflipGame game) {
        Player creator = Bukkit.getPlayer((UUID)game.getCreatorId());
        Player opponent = Bukkit.getPlayer((UUID)game.getOpponentId());
        Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> {
            if (creator != null) {
                creator.sendMessage("");
                creator.sendMessage("\u00a7e\u00a7l\ud83e\ude99 FLIPPING THE COIN...");
            }
            if (opponent != null) {
                opponent.sendMessage("");
                opponent.sendMessage("\u00a7e\u00a7l\ud83e\ude99 FLIPPING THE COIN...");
            }
            Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                game.flip();
                this.announceResult(game);
            }, 40L);
        });
    }

    private void announceResult(CoinflipGame game) {
        Player creator = Bukkit.getPlayer((UUID)game.getCreatorId());
        Player opponent = Bukkit.getPlayer((UUID)game.getOpponentId());
        Player winner = Bukkit.getPlayer((UUID)game.getWinnerId());
        Player loser = Bukkit.getPlayer((UUID)game.getLoserId());
        double totalPool = game.getPrizePool();
        double fee = totalPool * (this.houseFee / 100.0);
        double prize = totalPool - fee;
        if (winner != null) {
            this.economyManager.addBalance((OfflinePlayer)winner, prize);
        } else {
            this.economyManager.addBalance(Bukkit.getOfflinePlayer((UUID)game.getWinnerId()), prize);
        }
        this.updateStats(game.getWinnerId(), true, prize - game.getBetAmount());
        this.updateStats(game.getLoserId(), false, -game.getBetAmount());
        String resultMessage = this.buildResultMessage(game, prize, fee);
        if (creator != null) {
            creator.sendMessage(resultMessage);
            if (game.isWinner(creator.getUniqueId())) {
                creator.playSound(creator.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            } else {
                creator.playSound(creator.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            }
        }
        if (opponent != null) {
            opponent.sendMessage(resultMessage);
            if (game.isWinner(opponent.getUniqueId())) {
                opponent.playSound(opponent.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            } else {
                opponent.playSound(opponent.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            }
        }
        if (this.announceWins) {
            Bukkit.broadcastMessage((String)("\u00a76\u00a7l[Coinflip] \u00a7f" + game.getWinnerName() + " \u00a7awon \u00a7e" + this.economyManager.formatBalance(prize) + " \u00a7afrom \u00a7f" + game.getLoserName() + "\u00a7a! \u00a77(Result: " + game.getResult().getDisplayName() + ")"));
        }
        this.activeGames.remove(game.getGameId());
        this.playerGames.remove(game.getCreatorId());
        this.gameHistory.add(game);
        if (this.gameHistory.size() > 100) {
            this.gameHistory.remove(0);
        }
        this.saveDataAsync();
    }

    private String buildResultMessage(CoinflipGame game, double prize, double fee) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n");
        sb.append("\u00a78\u00a7m                                           \n");
        sb.append("\u00a76\u00a7l      \ud83e\ude99 COINFLIP RESULT\n");
        sb.append("\n");
        sb.append("\u00a78\u00a7m                                           \n");
        sb.append("\n");
        sb.append("  \u00a77Result: \u00a7e\u00a7l").append(game.getResult().getDisplayName().toUpperCase()).append("\n");
        sb.append("\n");
        sb.append("  \u00a7a\u00a7lWINNER: \u00a7f").append(game.getWinnerName()).append("\n");
        sb.append("  \u00a7c\u00a7lLOSER: \u00a7f").append(game.getLoserName()).append("\n");
        sb.append("\n");
        sb.append("  \u00a77Prize: \u00a7a").append(this.economyManager.formatBalance(prize)).append("\n");
        if (fee > 0.0) {
            sb.append("  \u00a77House fee: \u00a7c").append(this.economyManager.formatBalance(fee)).append(" (").append(this.houseFee).append("%)\n");
        }
        sb.append("\n");
        sb.append("\u00a78\u00a7m                                           ");
        return sb.toString();
    }

    public boolean cancelGame(Player player) {
        UUID gameId = this.playerGames.get(player.getUniqueId());
        if (gameId == null) {
            player.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cYou don't have an active game!");
            return false;
        }
        CoinflipGame game = this.activeGames.get(gameId);
        if (game == null || !game.isWaiting()) {
            player.sendMessage("\u00a7c\u00a7l[Coinflip] \u00a7cThis game cannot be cancelled!");
            return false;
        }
        game.cancel();
        this.economyManager.addBalance((OfflinePlayer)player, game.getBetAmount());
        this.activeGames.remove(gameId);
        this.playerGames.remove(player.getUniqueId());
        player.sendMessage("\u00a7a\u00a7l[Coinflip] \u00a7aGame cancelled! Refund: \u00a7e" + this.economyManager.formatBalance(game.getBetAmount()));
        this.saveDataAsync();
        return true;
    }

    private void expireGame(CoinflipGame game) {
        game.expire();
        this.economyManager.addBalance(Bukkit.getOfflinePlayer((UUID)game.getCreatorId()), game.getBetAmount());
        Player creator = Bukkit.getPlayer((UUID)game.getCreatorId());
        if (creator != null) {
            creator.sendMessage("\u00a7e\u00a7l[Coinflip] \u00a7eYour game expired. Refund: \u00a7a" + this.economyManager.formatBalance(game.getBetAmount()));
        }
        this.activeGames.remove(game.getGameId());
        this.playerGames.remove(game.getCreatorId());
    }

    public CoinflipGame findGameByCode(String code) {
        String upperCode = code.toUpperCase();
        for (CoinflipGame game : this.activeGames.values()) {
            if (!game.getGameCode().equals(upperCode) || !game.canJoin()) continue;
            return game;
        }
        return null;
    }

    public CoinflipGame getGame(UUID gameId) {
        return this.activeGames.get(gameId);
    }

    public List<CoinflipGame> getActiveGames() {
        return this.activeGames.values().stream().filter(CoinflipGame::canJoin).sorted((a, b) -> Double.compare(b.getBetAmount(), a.getBetAmount())).collect(Collectors.toList());
    }

    public List<CoinflipGame> getGameHistory() {
        return new ArrayList<CoinflipGame>(this.gameHistory);
    }

    public List<CoinflipGame> getPlayerGameHistory(UUID playerId) {
        return this.gameHistory.stream().filter(g -> g.isParticipant(playerId)).collect(Collectors.toList());
    }

    public CoinflipStats getPlayerStats(UUID playerId) {
        return this.playerStats.computeIfAbsent(playerId, k -> new CoinflipStats());
    }

    private void updateStats(UUID playerId, boolean won, double netProfit) {
        CoinflipStats stats = this.getPlayerStats(playerId);
        if (won) {
            stats.addWin(netProfit);
        } else {
            stats.addLoss(netProfit);
        }
    }

    public double getMinBet() {
        return this.minBet;
    }

    public double getMaxBet() {
        return this.maxBet;
    }

    public double getHouseFee() {
        return this.houseFee;
    }

    public int getActiveGameCount() {
        return (int)this.activeGames.values().stream().filter(CoinflipGame::canJoin).count();
    }

    public double getTotalActivePool() {
        return this.activeGames.values().stream().filter(CoinflipGame::canJoin).mapToDouble(CoinflipGame::getBetAmount).sum();
    }

    public void shutdown() {
        if (this.expirationTask != null) {
            this.expirationTask.cancel();
        }
        this.saveData();
    }

    public void saveDataAsync() {
        Bukkit.getScheduler().runTaskAsynchronously((Plugin)this.plugin, this::saveData);
    }

    public void saveData() {
        try {
            JSONObject data = new JSONObject();
            JSONArray gamesArray = new JSONArray();
            for (CoinflipGame coinflipGame : this.activeGames.values()) {
                gamesArray.put((Object)coinflipGame.toJSON());
            }
            data.put("activeGames", (Object)gamesArray);
            JSONArray historyArray = new JSONArray();
            for (CoinflipGame coinflipGame : this.gameHistory) {
                historyArray.put((Object)coinflipGame.toJSON());
            }
            data.put("gameHistory", (Object)historyArray);
            JSONObject jSONObject = new JSONObject();
            for (Map.Entry<UUID, CoinflipStats> entry : this.playerStats.entrySet()) {
                jSONObject.put(entry.getKey().toString(), (Object)entry.getValue().toJSON());
            }
            data.put("playerStats", (Object)jSONObject);
            data.put("version", (Object)"1.0");
            data.put("lastSaved", System.currentTimeMillis());
            FileWriter fileWriter = new FileWriter(this.coinflipFile);
            fileWriter.write(data.toString(2));
            fileWriter.close();
        }
        catch (IOException e) {
            this.logger.severe("\u00a7c[Coinflip] Error saving data: " + e.getMessage());
        }
    }

    public void loadData() {
        if (!this.coinflipFile.exists()) {
            this.logger.info("\u00a7e[Coinflip] Data file not found, creating a new one...");
            this.saveData();
            return;
        }
        try {
            CoinflipGame game;
            int i;
            String content = new String(Files.readAllBytes(this.coinflipFile.toPath()));
            JSONObject data = new JSONObject(content);
            if (data.has("activeGames")) {
                JSONArray gamesArray = data.getJSONArray("activeGames");
                for (i = 0; i < gamesArray.length(); ++i) {
                    game = CoinflipGame.fromJSON(gamesArray.getJSONObject(i));
                    if (!game.canJoin()) continue;
                    this.activeGames.put(game.getGameId(), game);
                    this.playerGames.put(game.getCreatorId(), game.getGameId());
                }
            }
            if (data.has("gameHistory")) {
                JSONArray historyArray = data.getJSONArray("gameHistory");
                for (i = 0; i < historyArray.length(); ++i) {
                    game = CoinflipGame.fromJSON(historyArray.getJSONObject(i));
                    this.gameHistory.add(game);
                }
            }
            if (data.has("playerStats")) {
                JSONObject statsObject = data.getJSONObject("playerStats");
                for (String key : statsObject.keySet()) {
                    UUID playerId = UUID.fromString(key);
                    CoinflipStats stats = CoinflipStats.fromJSON(statsObject.getJSONObject(key));
                    this.playerStats.put(playerId, stats);
                }
            }
            this.logger.info(String.format("\u00a7a[Coinflip] Data loaded: %d active games, %d in history", this.activeGames.size(), this.gameHistory.size()));
        }
        catch (Exception e) {
            this.logger.severe("\u00a7c[Coinflip] Error loading data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void adminCancelGame(UUID gameId) {
        CoinflipGame game = this.activeGames.get(gameId);
        if (game != null && game.isWaiting()) {
            game.cancel();
            this.economyManager.addBalance(Bukkit.getOfflinePlayer((UUID)game.getCreatorId()), game.getBetAmount());
            this.activeGames.remove(gameId);
            this.playerGames.remove(game.getCreatorId());
            this.saveDataAsync();
        }
    }

    public void adminCancelAllGames() {
        for (CoinflipGame game : new ArrayList<CoinflipGame>(this.activeGames.values())) {
            if (!game.isWaiting()) continue;
            game.cancel();
            this.economyManager.addBalance(Bukkit.getOfflinePlayer((UUID)game.getCreatorId()), game.getBetAmount());
        }
        this.activeGames.clear();
        this.playerGames.clear();
        this.saveDataAsync();
    }

    public static class CoinflipStats {
        private int gamesPlayed = 0;
        private int wins = 0;
        private int losses = 0;
        private double totalWinnings = 0.0;
        private double totalLosses = 0.0;
        private int currentWinStreak = 0;
        private int currentLossStreak = 0;
        private int bestWinStreak = 0;
        private int worstLossStreak = 0;

        public void addWin(double profit) {
            ++this.gamesPlayed;
            ++this.wins;
            this.totalWinnings += profit;
            ++this.currentWinStreak;
            this.currentLossStreak = 0;
            if (this.currentWinStreak > this.bestWinStreak) {
                this.bestWinStreak = this.currentWinStreak;
            }
        }

        public void addLoss(double loss) {
            ++this.gamesPlayed;
            ++this.losses;
            this.totalLosses += Math.abs(loss);
            ++this.currentLossStreak;
            this.currentWinStreak = 0;
            if (this.currentLossStreak > this.worstLossStreak) {
                this.worstLossStreak = this.currentLossStreak;
            }
        }

        public int getGamesPlayed() {
            return this.gamesPlayed;
        }

        public int getWins() {
            return this.wins;
        }

        public int getLosses() {
            return this.losses;
        }

        public double getWinRate() {
            return this.gamesPlayed > 0 ? (double)this.wins / (double)this.gamesPlayed * 100.0 : 0.0;
        }

        public double getTotalWinnings() {
            return this.totalWinnings;
        }

        public double getTotalLosses() {
            return this.totalLosses;
        }

        public double getNetProfit() {
            return this.totalWinnings - this.totalLosses;
        }

        public int getCurrentWinStreak() {
            return this.currentWinStreak;
        }

        public int getCurrentLossStreak() {
            return this.currentLossStreak;
        }

        public int getBestWinStreak() {
            return this.bestWinStreak;
        }

        public int getWorstLossStreak() {
            return this.worstLossStreak;
        }

        public JSONObject toJSON() {
            JSONObject json = new JSONObject();
            json.put("gamesPlayed", this.gamesPlayed);
            json.put("wins", this.wins);
            json.put("losses", this.losses);
            json.put("totalWinnings", this.totalWinnings);
            json.put("totalLosses", this.totalLosses);
            json.put("currentWinStreak", this.currentWinStreak);
            json.put("currentLossStreak", this.currentLossStreak);
            json.put("bestWinStreak", this.bestWinStreak);
            json.put("worstLossStreak", this.worstLossStreak);
            return json;
        }

        public static CoinflipStats fromJSON(JSONObject json) {
            CoinflipStats stats = new CoinflipStats();
            stats.gamesPlayed = json.optInt("gamesPlayed", 0);
            stats.wins = json.optInt("wins", 0);
            stats.losses = json.optInt("losses", 0);
            stats.totalWinnings = json.optDouble("totalWinnings", 0.0);
            stats.totalLosses = json.optDouble("totalLosses", 0.0);
            stats.currentWinStreak = json.optInt("currentWinStreak", 0);
            stats.currentLossStreak = json.optInt("currentLossStreak", 0);
            stats.bestWinStreak = json.optInt("bestWinStreak", 0);
            stats.worstLossStreak = json.optInt("worstLossStreak", 0);
            return stats;
        }
    }
}
