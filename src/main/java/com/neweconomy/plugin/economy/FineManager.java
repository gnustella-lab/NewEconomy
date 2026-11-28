/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.economy;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.Fine;
import com.neweconomy.plugin.economy.EconomyManager;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.json.JSONArray;
import org.json.JSONObject;

public class FineManager {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final EconomyManager economyManager;
    private final File finesFile;
    private final Map<UUID, Fine> fines;
    private final Map<UUID, List<UUID>> playerFines;
    private final List<Fine> fineHistory;
    private final double minFineAmount;
    private final double maxFineAmount;
    private final boolean blockActionsOnUnpaidFines;
    private final boolean announceFines;
    private final boolean autoPayOnJoin;
    private final double lateFeePercent;
    private final long lateFeeAfterHours;

    public FineManager(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.economyManager = plugin.getEconomyManager();
        this.finesFile = new File(plugin.getDataFolder(), "fines.json");
        this.fines = new ConcurrentHashMap<UUID, Fine>();
        this.playerFines = new ConcurrentHashMap<UUID, List<UUID>>();
        this.fineHistory = Collections.synchronizedList(new ArrayList());
        this.minFineAmount = plugin.getConfig().getDouble("fines.min-amount", 1.0);
        this.maxFineAmount = plugin.getConfig().getDouble("fines.max-amount", 100000.0);
        this.blockActionsOnUnpaidFines = plugin.getConfig().getBoolean("fines.block-actions-on-unpaid", false);
        this.announceFines = plugin.getConfig().getBoolean("fines.announce-fines", true);
        this.autoPayOnJoin = plugin.getConfig().getBoolean("fines.auto-pay-on-join", false);
        this.lateFeePercent = plugin.getConfig().getDouble("fines.late-fee-percent", 0.0);
        this.lateFeeAfterHours = plugin.getConfig().getLong("fines.late-fee-after-hours", 48L);
        this.loadData();
        this.logger.info("\u00a7a[Fines] Fine system initialized!");
    }

    public Fine issueFine(UUID issuerId, String issuerName, Player target, double amount, String reason) {
        if (amount < this.minFineAmount) {
            return null;
        }
        if (amount > this.maxFineAmount) {
            amount = this.maxFineAmount;
        }
        Fine fine = new Fine(target.getUniqueId(), target.getName(), issuerId, issuerName, amount, reason != null ? reason : "No reason specified");
        this.fines.put(fine.getFineId(), fine);
        this.playerFines.computeIfAbsent(target.getUniqueId(), k -> new ArrayList()).add(fine.getFineId());
        target.sendMessage("");
        target.sendMessage("\u00a78\u00a7m                                           ");
        target.sendMessage("\u00a7c\u00a7l   \u26a0 YOU RECEIVED A FINE!");
        target.sendMessage("");
        target.sendMessage("  \u00a77Code: \u00a7e" + fine.getFineCode());
        target.sendMessage("  \u00a77Amount: \u00a7c" + this.economyManager.formatBalance(amount));
        target.sendMessage("  \u00a77Reason: \u00a7f" + fine.getReason());
        target.sendMessage("  \u00a77Issued by: \u00a7f" + issuerName);
        target.sendMessage("");
        target.sendMessage("  \u00a7eUse /fine pay " + fine.getFineCode() + " \u00a7eto pay");
        target.sendMessage("\u00a78\u00a7m                                           ");
        if (this.announceFines) {
            Bukkit.broadcastMessage((String)("\u00a7c\u00a7l[Fine] \u00a7f" + target.getName() + " \u00a7creceived a fine of \u00a7e" + this.economyManager.formatBalance(amount) + " \u00a7cfor: \u00a77" + fine.getReason()));
        }
        this.saveDataAsync();
        return fine;
    }

    public Fine issueConsoleFine(Player target, double amount, String reason) {
        return this.issueFine(null, "Console", target, amount, reason);
    }

    public boolean payFine(Player player, String fineCode) {
        Fine fine = this.findFineByCode(fineCode);
        if (fine == null) {
            player.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cFine not found! Code: \u00a7e" + fineCode);
            return false;
        }
        return this.payFine(player, fine);
    }

    public boolean payFine(Player player, Fine fine) {
        if (!fine.getTargetId().equals(player.getUniqueId())) {
            player.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cThis fine does not belong to you!");
            return false;
        }
        if (!fine.isActive()) {
            if (fine.isPaid()) {
                player.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cThis fine has already been paid!");
            } else if (fine.isPardoned()) {
                player.sendMessage("\u00a7e\u00a7l[Fine] \u00a7eThis fine was forgiven!");
            }
            return false;
        }
        double totalAmount = this.calculateTotalWithLateFee(fine);
        if (!this.economyManager.hasBalance((OfflinePlayer)player, totalAmount)) {
            player.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cYou don't have enough balance!");
            player.sendMessage("\u00a77Required: \u00a7e" + this.economyManager.formatBalance(totalAmount));
            return false;
        }
        this.economyManager.removeBalance((OfflinePlayer)player, totalAmount);
        fine.pay();
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7a\u00a7l   \u2713 FINE PAID SUCCESSFULLY");
        player.sendMessage("");
        player.sendMessage("  \u00a77Code: \u00a7e" + fine.getFineCode());
        player.sendMessage("  \u00a77Amount paid: \u00a7a" + this.economyManager.formatBalance(totalAmount));
        player.sendMessage("  \u00a77New balance: \u00a7a" + this.economyManager.formatBalance(this.economyManager.getBalance((OfflinePlayer)player)));
        player.sendMessage("\u00a78\u00a7m                                           ");
        this.fines.remove(fine.getFineId());
        List<UUID> playerFineList = this.playerFines.get(player.getUniqueId());
        if (playerFineList != null) {
            playerFineList.remove(fine.getFineId());
        }
        this.fineHistory.add(fine);
        this.saveDataAsync();
        return true;
    }

    public boolean payAllFines(Player player) {
        List<Fine> activeFines = this.getPlayerActiveFines(player.getUniqueId());
        if (activeFines.isEmpty()) {
            player.sendMessage("\u00a7a\u00a7l[Fine] \u00a7aYou don't have any pending fines!");
            return false;
        }
        double totalAmount = activeFines.stream().mapToDouble(this::calculateTotalWithLateFee).sum();
        if (!this.economyManager.hasBalance((OfflinePlayer)player, totalAmount)) {
            player.sendMessage("\u00a7c\u00a7l[Fine] \u00a7cYou don't have enough balance to pay all fines!");
            player.sendMessage("\u00a77Total required: \u00a7e" + this.economyManager.formatBalance(totalAmount));
            return false;
        }
        this.economyManager.removeBalance((OfflinePlayer)player, totalAmount);
        int count = 0;
        for (Fine fine : activeFines) {
            fine.pay();
            this.fines.remove(fine.getFineId());
            this.fineHistory.add(fine);
            ++count;
        }
        this.playerFines.remove(player.getUniqueId());
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7a\u00a7l   \u2713 ALL FINES PAID");
        player.sendMessage("");
        player.sendMessage("  \u00a77Paid fines: \u00a7e" + count);
        player.sendMessage("  \u00a77Total amount: \u00a7a" + this.economyManager.formatBalance(totalAmount));
        player.sendMessage("  \u00a77New balance: \u00a7a" + this.economyManager.formatBalance(this.economyManager.getBalance((OfflinePlayer)player)));
        player.sendMessage("\u00a78\u00a7m                                           ");
        this.saveDataAsync();
        return true;
    }

    public boolean pardonFine(UUID pardonerId, String pardonerName, String fineCode) {
        Fine fine = this.findFineByCode(fineCode);
        if (fine == null) {
            return false;
        }
        return this.pardonFine(pardonerId, pardonerName, fine);
    }

    public boolean pardonFine(UUID pardonerId, String pardonerName, Fine fine) {
        if (!fine.isActive()) {
            return false;
        }
        fine.pardon(pardonerId, pardonerName);
        Player target = Bukkit.getPlayer((UUID)fine.getTargetId());
        if (target != null) {
            target.sendMessage("\u00a7a\u00a7l[Fine] \u00a7aYour fine of \u00a7e" + this.economyManager.formatBalance(fine.getAmount()) + " \u00a7awas forgiven by \u00a7f" + pardonerName + "\u00a7a!");
        }
        this.fines.remove(fine.getFineId());
        List<UUID> playerFineList = this.playerFines.get(fine.getTargetId());
        if (playerFineList != null) {
            playerFineList.remove(fine.getFineId());
        }
        this.fineHistory.add(fine);
        this.saveDataAsync();
        return true;
    }

    public double calculateTotalWithLateFee(Fine fine) {
        if (this.lateFeePercent <= 0.0 || this.lateFeeAfterHours <= 0L) {
            return fine.getAmount();
        }
        long hoursSinceIssued = fine.getAgeInHours();
        if (hoursSinceIssued < this.lateFeeAfterHours) {
            return fine.getAmount();
        }
        long latePeriods = (hoursSinceIssued - this.lateFeeAfterHours) / 24L + 1L;
        double lateFee = fine.getAmount() * (this.lateFeePercent / 100.0) * (double)latePeriods;
        return fine.getAmount() + lateFee;
    }

    public Fine findFineByCode(String code) {
        String upperCode = code.toUpperCase();
        for (Fine fine : this.fines.values()) {
            if (!fine.getFineCode().equals(upperCode)) continue;
            return fine;
        }
        return null;
    }

    public Fine getFine(UUID fineId) {
        return this.fines.get(fineId);
    }

    public List<Fine> getPlayerActiveFines(UUID playerId) {
        List<UUID> fineIds = this.playerFines.getOrDefault(playerId, new ArrayList<UUID>());
        return fineIds.stream().map(this.fines::get).filter(Objects::nonNull).filter(Fine::isActive).collect(Collectors.toList());
    }

    public List<Fine> getPlayerAllFines(UUID playerId) {
        List<UUID> fineIds = this.playerFines.getOrDefault(playerId, new ArrayList<UUID>());
        List<Fine> result = fineIds.stream().map(this.fines::get).filter(Objects::nonNull).collect(Collectors.toList());
        result.addAll(this.fineHistory.stream().filter(f -> f.getTargetId().equals(playerId)).collect(Collectors.toList()));
        return result;
    }

    public double getPlayerTotalDebt(UUID playerId) {
        return this.getPlayerActiveFines(playerId).stream().mapToDouble(this::calculateTotalWithLateFee).sum();
    }

    public boolean hasUnpaidFines(UUID playerId) {
        return !this.getPlayerActiveFines(playerId).isEmpty();
    }

    public int getUnpaidFineCount(UUID playerId) {
        return this.getPlayerActiveFines(playerId).size();
    }

    public List<Fine> getAllActiveFines() {
        return this.fines.values().stream().filter(Fine::isActive).sorted((a, b) -> Long.compare(b.getIssuedTime(), a.getIssuedTime())).collect(Collectors.toList());
    }

    public double getTotalUnpaidFines() {
        return this.fines.values().stream().filter(Fine::isActive).mapToDouble(Fine::getAmount).sum();
    }

    public int getActiveFineCount() {
        return (int)this.fines.values().stream().filter(Fine::isActive).count();
    }

    public List<Fine> getFineHistory() {
        return new ArrayList<Fine>(this.fineHistory);
    }

    public List<Fine> getIssuedFines(UUID issuerId) {
        ArrayList<Fine> result = new ArrayList<Fine>();
        result.addAll(this.fines.values().stream().filter(f -> f.getIssuerId() != null && f.getIssuerId().equals(issuerId)).collect(Collectors.toList()));
        result.addAll(this.fineHistory.stream().filter(f -> f.getIssuerId() != null && f.getIssuerId().equals(issuerId)).collect(Collectors.toList()));
        return result;
    }

    public boolean isBlockActionsOnUnpaidFines() {
        return this.blockActionsOnUnpaidFines;
    }

    public double getMinFineAmount() {
        return this.minFineAmount;
    }

    public double getMaxFineAmount() {
        return this.maxFineAmount;
    }

    public void handlePlayerJoin(Player player) {
        List<Fine> activeFines = this.getPlayerActiveFines(player.getUniqueId());
        if (activeFines.isEmpty()) {
            return;
        }
        double totalDebt = this.getPlayerTotalDebt(player.getUniqueId());
        if (this.autoPayOnJoin && this.economyManager.hasBalance((OfflinePlayer)player, totalDebt)) {
            this.payAllFines(player);
            return;
        }
        player.sendMessage("");
        player.sendMessage("\u00a7c\u00a7l\u26a0 YOU HAVE PENDING FINES!");
        player.sendMessage("\u00a77Quantity: \u00a7e" + activeFines.size());
        player.sendMessage("\u00a77Total amount: \u00a7c" + this.economyManager.formatBalance(totalDebt));
        player.sendMessage("\u00a77Use \u00a7e/fine list \u00a77to view details");
        player.sendMessage("");
    }

    public void shutdown() {
        this.saveData();
    }

    public void saveDataAsync() {
        Bukkit.getScheduler().runTaskAsynchronously((Plugin)this.plugin, this::saveData);
    }

    public void saveData() {
        try {
            int start;
            JSONObject data = new JSONObject();
            JSONArray finesArray = new JSONArray();
            for (Fine fine : this.fines.values()) {
                finesArray.put((Object)fine.toJSON());
            }
            data.put("activeFines", (Object)finesArray);
            JSONArray historyArray = new JSONArray();
            for (int i = start = Math.max(0, this.fineHistory.size() - 200); i < this.fineHistory.size(); ++i) {
                historyArray.put((Object)this.fineHistory.get(i).toJSON());
            }
            data.put("fineHistory", (Object)historyArray);
            data.put("version", (Object)"1.0");
            data.put("lastSaved", System.currentTimeMillis());
            FileWriter writer = new FileWriter(this.finesFile);
            writer.write(data.toString(2));
            writer.close();
        }
        catch (IOException e) {
            this.logger.severe("\u00a7c[Fines] Error saving data: " + e.getMessage());
        }
    }

    public void loadData() {
        if (!this.finesFile.exists()) {
            this.logger.info("\u00a7e[Fines] Data file not found, creating a new one...");
            this.saveData();
            return;
        }
        try {
            Fine fine;
            int i;
            String content = new String(Files.readAllBytes(this.finesFile.toPath()));
            JSONObject data = new JSONObject(content);
            if (data.has("activeFines")) {
                JSONArray finesArray = data.getJSONArray("activeFines");
                for (i = 0; i < finesArray.length(); ++i) {
                    fine = Fine.fromJSON(finesArray.getJSONObject(i));
                    if (fine.isActive()) {
                        this.fines.put(fine.getFineId(), fine);
                        this.playerFines.computeIfAbsent(fine.getTargetId(), k -> new ArrayList()).add(fine.getFineId());
                        continue;
                    }
                    this.fineHistory.add(fine);
                }
            }
            if (data.has("fineHistory")) {
                JSONArray historyArray = data.getJSONArray("fineHistory");
                for (i = 0; i < historyArray.length(); ++i) {
                    fine = Fine.fromJSON(historyArray.getJSONObject(i));
                    this.fineHistory.add(fine);
                }
            }
            this.logger.info(String.format("\u00a7a[Fines] Data loaded: %d active fines, %d in history", this.fines.size(), this.fineHistory.size()));
        }
        catch (Exception e) {
            this.logger.severe("\u00a7c[Fines] Error loading data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void adminRemoveFine(String fineCode) {
        Fine fine = this.findFineByCode(fineCode);
        if (fine != null) {
            this.fines.remove(fine.getFineId());
            List<UUID> playerFineList = this.playerFines.get(fine.getTargetId());
            if (playerFineList != null) {
                playerFineList.remove(fine.getFineId());
            }
            this.saveDataAsync();
        }
    }

    public void adminClearPlayerFines(UUID playerId) {
        List<Fine> activeFines = this.getPlayerActiveFines(playerId);
        for (Fine fine : activeFines) {
            fine.pardon(null, "Admin");
            this.fines.remove(fine.getFineId());
            this.fineHistory.add(fine);
        }
        this.playerFines.remove(playerId);
        this.saveDataAsync();
    }

    public void adminSetFineAmount(String fineCode, double newAmount) {
        Fine fine = this.findFineByCode(fineCode);
        if (fine != null && fine.isActive()) {
            this.logger.info("\u00a7e[Fines] Attempt to modify fine value " + fineCode + " to " + newAmount + " (not supported)");
        }
    }

    public List<Fine> searchFines(String query) {
        String lowerQuery = query.toLowerCase();
        ArrayList<Fine> results = new ArrayList<Fine>();
        results.addAll(this.fines.values().stream().filter(f -> f.getTargetName().toLowerCase().contains(lowerQuery) || f.getFineCode().toLowerCase().contains(lowerQuery) || f.getReason() != null && f.getReason().toLowerCase().contains(lowerQuery)).collect(Collectors.toList()));
        results.addAll(this.fineHistory.stream().filter(f -> f.getTargetName().toLowerCase().contains(lowerQuery) || f.getFineCode().toLowerCase().contains(lowerQuery) || f.getReason() != null && f.getReason().toLowerCase().contains(lowerQuery)).collect(Collectors.toList()));
        return results;
    }

    public Map<String, Object> getStatistics() {
        HashMap<String, Object> stats = new HashMap<String, Object>();
        stats.put("totalActiveFines", this.getActiveFineCount());
        stats.put("totalUnpaidAmount", this.getTotalUnpaidFines());
        stats.put("totalHistoryCount", this.fineHistory.size());
        double totalPaid = this.fineHistory.stream().filter(Fine::isPaid).mapToDouble(Fine::getAmount).sum();
        stats.put("totalPaidAmount", totalPaid);
        double totalPardoned = this.fineHistory.stream().filter(Fine::isPardoned).mapToDouble(Fine::getAmount).sum();
        stats.put("totalPardonedAmount", totalPardoned);
        return stats;
    }
}
