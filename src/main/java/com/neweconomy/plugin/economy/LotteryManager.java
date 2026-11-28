/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.economy;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.LotteryTicket;
import com.neweconomy.plugin.economy.EconomyManager;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.json.JSONArray;
import org.json.JSONObject;

public class LotteryManager {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final EconomyManager economyManager;
    private final File lotteryFile;
    private final Map<UUID, List<LotteryTicket>> playerTickets;
    private final List<LotteryTicket> currentRoundTickets;
    private final List<int[]> winningHistory;
    private int currentRound;
    private double currentJackpot;
    private int[] lastWinningNumbers;
    private long lastDrawTime;
    private long nextDrawTime;
    private BukkitTask drawTask;
    private final double ticketPrice;
    private final int numbersPerTicket;
    private final int maxNumber;
    private final int maxTicketsPerPlayer;
    private final long drawIntervalHours;
    private final double jackpotStartAmount;
    private final double jackpotPercentage;

    public LotteryManager(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.economyManager = plugin.getEconomyManager();
        this.lotteryFile = new File(plugin.getDataFolder(), "lottery.json");
        this.playerTickets = new ConcurrentHashMap<UUID, List<LotteryTicket>>();
        this.currentRoundTickets = Collections.synchronizedList(new ArrayList());
        this.winningHistory = Collections.synchronizedList(new ArrayList());
        this.ticketPrice = plugin.getConfig().getDouble("lottery.ticket-price", 50.0);
        this.numbersPerTicket = plugin.getConfig().getInt("lottery.numbers-per-ticket", 5);
        this.maxNumber = plugin.getConfig().getInt("lottery.max-number", 30);
        this.maxTicketsPerPlayer = plugin.getConfig().getInt("lottery.max-tickets-per-player", 10);
        this.drawIntervalHours = plugin.getConfig().getLong("lottery.draw-interval-hours", 24L);
        this.jackpotStartAmount = plugin.getConfig().getDouble("lottery.jackpot-start", 1000.0);
        this.jackpotPercentage = plugin.getConfig().getDouble("lottery.jackpot-percentage", 70.0);
        this.currentRound = 1;
        this.currentJackpot = this.jackpotStartAmount;
        this.lastDrawTime = 0L;
        this.nextDrawTime = System.currentTimeMillis() + this.drawIntervalHours * 60L * 60L * 1000L;
        this.loadData();
        this.startDrawScheduler();
        this.logger.info("\u00a7a[Lottery] Lottery system initialized!");
    }

    private void startDrawScheduler() {
        long ticksUntilDraw = Math.max(20L, (this.nextDrawTime - System.currentTimeMillis()) / 50L);
        this.drawTask = Bukkit.getScheduler().runTaskTimer((Plugin)this.plugin, () -> {
            if (System.currentTimeMillis() >= this.nextDrawTime) {
                this.performDraw();
            }
        }, ticksUntilDraw, 1200L);
    }

    public LotteryTicket buyTicket(Player player, int[] numbers) {
        if (numbers.length != this.numbersPerTicket) {
            return null;
        }
        for (int num : numbers) {
            if (num >= 1 && num <= this.maxNumber) continue;
            return null;
        }
        HashSet<Integer> uniqueNumbers = new HashSet<Integer>();
        for (int num : numbers) {
            if (uniqueNumbers.add(num)) continue;
            return null;
        }
        List<LotteryTicket> existingTickets = this.playerTickets.getOrDefault(player.getUniqueId(), new ArrayList<LotteryTicket>());
        long currentRoundTicketCount = existingTickets.stream().filter(t -> t.getLotteryRound() == this.currentRound).count();
        if (currentRoundTicketCount >= (long)this.maxTicketsPerPlayer) {
            return null;
        }
        if (!this.economyManager.hasBalance((OfflinePlayer)player, this.ticketPrice)) {
            return null;
        }
        LotteryTicket ticket = new LotteryTicket(player.getUniqueId(), player.getName(), numbers, this.ticketPrice, this.currentRound);
        this.economyManager.removeBalance((OfflinePlayer)player, this.ticketPrice);
        this.currentJackpot += this.ticketPrice * (this.jackpotPercentage / 100.0);
        this.playerTickets.computeIfAbsent(player.getUniqueId(), k -> new ArrayList()).add(ticket);
        this.currentRoundTickets.add(ticket);
        this.saveDataAsync();
        return ticket;
    }

    public LotteryTicket buyRandomTicket(Player player) {
        int[] randomNumbers = this.generateRandomNumbers();
        return this.buyTicket(player, randomNumbers);
    }

    public int[] generateRandomNumbers() {
        Random random = new Random();
        TreeSet<Integer> numbers = new TreeSet<Integer>();
        while (numbers.size() < this.numbersPerTicket) {
            numbers.add(random.nextInt(this.maxNumber) + 1);
        }
        return numbers.stream().mapToInt(Integer::intValue).toArray();
    }

    public void performDraw() {
        int[] winningNumbers = this.generateRandomNumbers();
        this.lastWinningNumbers = winningNumbers;
        HashMap<Integer, List<LotteryTicket>> winnersByMatches = new HashMap<Integer, List<LotteryTicket>>();
        for (LotteryTicket ticket : this.currentRoundTickets) {
            int matches = ticket.countMatchingNumbers(winningNumbers);
            if (matches < 3) continue;
            winnersByMatches.computeIfAbsent(matches, k -> new ArrayList()).add(ticket);
        }
        double remainingJackpot = this.currentJackpot;
        HashMap<UUID, Double> prizes = new HashMap<UUID, Double>();
        List<LotteryTicket> jackpotWinners = winnersByMatches.getOrDefault(this.numbersPerTicket, new ArrayList<LotteryTicket>());
        if (!jackpotWinners.isEmpty()) {
            double jackpotPrize = remainingJackpot * 0.5;
            double perWinner = jackpotPrize / (double)jackpotWinners.size();
            for (LotteryTicket winner : jackpotWinners) {
                prizes.merge(winner.getPlayerId(), perWinner, Double::sum);
            }
            remainingJackpot -= jackpotPrize;
        }
        for (int matches = this.numbersPerTicket - 1; matches >= 3; --matches) {
            List<LotteryTicket> winners = winnersByMatches.getOrDefault(matches, new ArrayList<LotteryTicket>());
            if (winners.isEmpty()) continue;
            double prizePool = remainingJackpot * this.getPrizePercentage(matches);
            double perWinner = prizePool / (double)winners.size();
            for (LotteryTicket winner : winners) {
                prizes.merge(winner.getPlayerId(), perWinner, Double::sum);
            }
        }
        for (Map.Entry entry : prizes.entrySet()) {
            Player winner = Bukkit.getPlayer((UUID)((UUID)entry.getKey()));
            if (winner == null) continue;
            this.economyManager.addBalance((OfflinePlayer)winner, (Double)entry.getValue());
            winner.sendMessage("");
            winner.sendMessage("\u00a78\u00a7m                                           ");
            winner.sendMessage("\u00a76\u00a7l   \ud83c\udfb0 CONGRATULATIONS! YOU WON THE LOTTERY!");
            winner.sendMessage("");
            winner.sendMessage("  \u00a77Prize: \u00a7a\u00a7l" + this.economyManager.formatBalance((Double)entry.getValue()));
            winner.sendMessage("  \u00a77Drawn numbers: \u00a7e" + this.formatNumbers(winningNumbers));
            winner.sendMessage("\u00a78\u00a7m                                           ");
        }
        Bukkit.broadcastMessage((String)"");
        Bukkit.broadcastMessage((String)"\u00a78\u00a7m                                                    ");
        Bukkit.broadcastMessage((String)("\u00a76\u00a7l        \ud83c\udfb0 LOTTERY RESULT - " + this.currentRound));
        Bukkit.broadcastMessage((String)"");
        Bukkit.broadcastMessage((String)("  \u00a77Drawn numbers: \u00a7e\u00a7l" + this.formatNumbers(winningNumbers)));
        Bukkit.broadcastMessage((String)("  \u00a77Jackpot: \u00a7a" + this.economyManager.formatBalance(this.currentJackpot)));
        Bukkit.broadcastMessage((String)("  \u00a77Total tickets: \u00a7f" + this.currentRoundTickets.size()));
        if (!jackpotWinners.isEmpty()) {
            String winners = jackpotWinners.stream().map(LotteryTicket::getPlayerName).distinct().collect(Collectors.joining(", "));
            Bukkit.broadcastMessage((String)("  \u00a7a\u00a7l\u2605 JACKPOT WINNERS: \u00a7f" + winners));
        } else {
            Bukkit.broadcastMessage((String)"  \u00a7c\u00a7l\u2605 No jackpot winner!");
        }
        Bukkit.broadcastMessage((String)"\u00a78\u00a7m                                                    ");
        this.winningHistory.add(winningNumbers);
        if (this.winningHistory.size() > 50) {
            this.winningHistory.remove(0);
        }
        this.lastDrawTime = System.currentTimeMillis();
        this.nextDrawTime = this.lastDrawTime + this.drawIntervalHours * 60L * 60L * 1000L;
        ++this.currentRound;
        this.currentRoundTickets.clear();
        if (jackpotWinners.isEmpty()) {
            Bukkit.broadcastMessage((String)"\u00a7e\u00a7l\ud83c\udfb0 The jackpot rolled over to the next round!");
        } else {
            this.currentJackpot = this.jackpotStartAmount;
        }
        this.saveDataAsync();
    }

    private double getPrizePercentage(int matches) {
        switch (matches) {
            case 5: {
                return 0.5;
            }
            case 4: {
                return 0.25;
            }
            case 3: {
                return 0.1;
            }
        }
        return 0.0;
    }

    public String formatNumbers(int[] numbers) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < numbers.length; ++i) {
            sb.append(numbers[i]);
            if (i >= numbers.length - 1) continue;
            sb.append(" - ");
        }
        return sb.toString();
    }

    public List<LotteryTicket> getPlayerTickets(UUID playerId) {
        return this.playerTickets.getOrDefault(playerId, new ArrayList());
    }

    public List<LotteryTicket> getPlayerCurrentRoundTickets(UUID playerId) {
        return this.getPlayerTickets(playerId).stream().filter(t -> t.getLotteryRound() == this.currentRound).collect(Collectors.toList());
    }

    public int getCurrentRound() {
        return this.currentRound;
    }

    public double getCurrentJackpot() {
        return this.currentJackpot;
    }

    public int[] getLastWinningNumbers() {
        return this.lastWinningNumbers;
    }

    public long getNextDrawTime() {
        return this.nextDrawTime;
    }

    public String getTimeUntilDraw() {
        long millis = this.nextDrawTime - System.currentTimeMillis();
        if (millis < 0L) {
            return "Em breve";
        }
        long hours = millis / 3600000L;
        long minutes = millis / 60000L % 60L;
        long seconds = millis / 1000L % 60L;
        return String.format("%02dh %02dm %02ds", hours, minutes, seconds);
    }

    public double getTicketPrice() {
        return this.ticketPrice;
    }

    public int getNumbersPerTicket() {
        return this.numbersPerTicket;
    }

    public int getMaxNumber() {
        return this.maxNumber;
    }

    public int getMaxTicketsPerPlayer() {
        return this.maxTicketsPerPlayer;
    }

    public int getCurrentRoundTicketCount() {
        return this.currentRoundTickets.size();
    }

    public List<int[]> getWinningHistory() {
        return new ArrayList<int[]>(this.winningHistory);
    }

    public void shutdown() {
        if (this.drawTask != null) {
            this.drawTask.cancel();
        }
        this.saveData();
    }

    public void saveDataAsync() {
        Bukkit.getScheduler().runTaskAsynchronously((Plugin)this.plugin, this::saveData);
    }

    public void saveData() {
        try {
            JSONObject data = new JSONObject();
            data.put("currentRound", this.currentRound);
            data.put("currentJackpot", this.currentJackpot);
            data.put("lastDrawTime", this.lastDrawTime);
            data.put("nextDrawTime", this.nextDrawTime);
            if (this.lastWinningNumbers != null) {
                data.put("lastWinningNumbers", (Object)this.formatNumbers(this.lastWinningNumbers).replace(" - ", ","));
            }
            JSONArray ticketsArray = new JSONArray();
            for (LotteryTicket lotteryTicket : this.currentRoundTickets) {
                ticketsArray.put((Object)lotteryTicket.toJSON());
            }
            data.put("currentRoundTickets", (Object)ticketsArray);
            JSONArray historyArray = new JSONArray();
            for (int[] winning : this.winningHistory) {
                historyArray.put((Object)this.formatNumbers(winning).replace(" - ", ","));
            }
            data.put("winningHistory", (Object)historyArray);
            data.put("version", (Object)"1.0");
            data.put("lastSaved", System.currentTimeMillis());
            FileWriter fileWriter = new FileWriter(this.lotteryFile);
            fileWriter.write(data.toString(2));
            fileWriter.close();
        }
        catch (IOException e) {
            this.logger.severe("\u00a7c[Lottery] Error saving data: " + e.getMessage());
        }
    }

    public void loadData() {
        if (!this.lotteryFile.exists()) {
            this.logger.info("\u00a7e[Lottery] Data file not found, creating a new one...");
            this.saveData();
            return;
        }
        try {
            int i;
            String content = new String(Files.readAllBytes(this.lotteryFile.toPath()));
            JSONObject data = new JSONObject(content);
            this.currentRound = data.optInt("currentRound", 1);
            this.currentJackpot = data.optDouble("currentJackpot", this.jackpotStartAmount);
            this.lastDrawTime = data.optLong("lastDrawTime", 0L);
            this.nextDrawTime = data.optLong("nextDrawTime", System.currentTimeMillis() + this.drawIntervalHours * 60L * 60L * 1000L);
            String lastWinningStr = data.optString("lastWinningNumbers", "");
            if (!lastWinningStr.isEmpty()) {
                String[] parts = lastWinningStr.split(",");
                this.lastWinningNumbers = new int[parts.length];
                for (i = 0; i < parts.length; ++i) {
                    this.lastWinningNumbers[i] = Integer.parseInt(parts[i].trim());
                }
            }
            if (data.has("currentRoundTickets")) {
                JSONArray ticketsArray = data.getJSONArray("currentRoundTickets");
                for (i = 0; i < ticketsArray.length(); ++i) {
                    LotteryTicket ticket = LotteryTicket.fromJSON(ticketsArray.getJSONObject(i));
                    this.currentRoundTickets.add(ticket);
                    this.playerTickets.computeIfAbsent(ticket.getPlayerId(), k -> new ArrayList()).add(ticket);
                }
            }
            if (data.has("winningHistory")) {
                JSONArray historyArray = data.getJSONArray("winningHistory");
                for (i = 0; i < historyArray.length(); ++i) {
                    String[] parts = historyArray.getString(i).split(",");
                    int[] winning = new int[parts.length];
                    for (int j = 0; j < parts.length; ++j) {
                        winning[j] = Integer.parseInt(parts[j].trim());
                    }
                    this.winningHistory.add(winning);
                }
            }
            this.logger.info(String.format("\u00a7a[Lottery] Data loaded: Round %d, Jackpot %s, %d tickets", this.currentRound, this.economyManager.formatBalance(this.currentJackpot), this.currentRoundTickets.size()));
        }
        catch (Exception e) {
            this.logger.severe("\u00a7c[Lottery] Error loading data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void forceDraw() {
        this.performDraw();
    }

    public void setJackpot(double amount) {
        this.currentJackpot = amount;
        this.saveDataAsync();
    }

    public void addToJackpot(double amount) {
        this.currentJackpot += amount;
        this.saveDataAsync();
    }
}
