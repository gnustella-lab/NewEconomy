/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.economy;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.PlayerAccount;
import com.neweconomy.plugin.data.Transaction;
import com.neweconomy.plugin.events.EconomyTransactionEvent;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;
import org.json.JSONArray;
import org.json.JSONObject;

public class EconomyManager {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final Map<UUID, PlayerAccount> accounts;
    private final List<Transaction> transactionHistory;
    private final File dataFile;
    private final File transactionsFile;
    private final String currencyName;
    private final String currencySymbol;
    private final double startingBalance;
    private final boolean enableTransactionFees;
    private final double transactionFeePercent;

    public EconomyManager(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.accounts = new ConcurrentHashMap<UUID, PlayerAccount>();
        this.transactionHistory = Collections.synchronizedList(new ArrayList());
        this.dataFile = new File(plugin.getDataFolder(), "accounts.json");
        this.transactionsFile = new File(plugin.getDataFolder(), "transactions.json");
        this.currencyName = plugin.getConfig().getString("currency.name", "Moedas");
        this.currencySymbol = plugin.getConfig().getString("currency.symbol", "$");
        this.startingBalance = plugin.getConfig().getDouble("economy.starting-balance", 100.0);
        this.enableTransactionFees = plugin.getConfig().getBoolean("economy.transaction-fees.enabled", false);
        this.transactionFeePercent = plugin.getConfig().getDouble("economy.transaction-fees.percent", 1.0);
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        this.loadData();
        this.loadTransactions();
        this.startAutoSave();
        this.logger.info("\u00a7a[Economy Manager] Economy system initialized!");
    }

    private void startAutoSave() {
        int saveInterval = this.plugin.getConfig().getInt("storage.save-interval-minutes", 5);
        Bukkit.getScheduler().runTaskTimerAsynchronously((Plugin)this.plugin, () -> {
            this.saveDataAsync();
            this.logger.info("\u00a7a[Economy] Auto-save completed!");
        }, 1200L * (long)saveInterval, 1200L * (long)saveInterval);
    }

    public PlayerAccount getAccount(UUID playerId) {
        return this.accounts.get(playerId);
    }

    public PlayerAccount getAccount(OfflinePlayer player) {
        return this.getAccount(player.getUniqueId());
    }

    public PlayerAccount createAccount(UUID playerId, String playerName) {
        if (this.accounts.containsKey(playerId)) {
            return this.accounts.get(playerId);
        }
        PlayerAccount account = new PlayerAccount(playerId, playerName, this.startingBalance);
        this.accounts.put(playerId, account);
        this.saveDataAsync();
        this.logger.info(String.format("\u00a7a[Economy] Created new account for %s with starting balance of %s%.2f", playerName, this.currencySymbol, this.startingBalance));
        return account;
    }

    public PlayerAccount getOrCreateAccount(OfflinePlayer player) {
        PlayerAccount account = this.getAccount(player.getUniqueId());
        if (account == null) {
            account = this.createAccount(player.getUniqueId(), player.getName());
        }
        return account;
    }

    public double getBalance(OfflinePlayer player) {
        PlayerAccount account = this.getOrCreateAccount(player);
        return account.getBalance();
    }

    public boolean hasBalance(OfflinePlayer player, double amount) {
        PlayerAccount account = this.getOrCreateAccount(player);
        return account.hasBalance(amount);
    }

    public boolean addBalance(OfflinePlayer player, double amount) {
        if (amount < 0.0) {
            return false;
        }
        PlayerAccount account = this.getOrCreateAccount(player);
        boolean success = account.addBalance(amount);
        if (success) {
            if (this.plugin.isFeatureEnabled("transaction-history")) {
                Transaction transaction = new Transaction(null, player.getUniqueId(), amount, Transaction.TransactionType.ADMIN_ADD, "Admin added balance");
                this.transactionHistory.add(transaction);
            }
            this.saveDataAsync();
            this.logger.info(String.format("\u00a7a[Economy] Added %s%.2f to %s's account", this.currencySymbol, amount, player.getName()));
        }
        return success;
    }

    public boolean removeBalance(OfflinePlayer player, double amount) {
        if (amount < 0.0) {
            return false;
        }
        PlayerAccount account = this.getOrCreateAccount(player);
        boolean success = account.removeBalance(amount);
        if (success) {
            if (this.plugin.isFeatureEnabled("transaction-history")) {
                Transaction transaction = new Transaction(player.getUniqueId(), null, amount, Transaction.TransactionType.ADMIN_REMOVE, "Admin removed balance");
                this.transactionHistory.add(transaction);
            }
            this.saveDataAsync();
            this.logger.info(String.format("\u00a7a[Economy] Removed %s%.2f from %s's account", this.currencySymbol, amount, player.getName()));
        }
        return success;
    }

    public boolean setBalance(OfflinePlayer player, double amount) {
        if (amount < 0.0) {
            return false;
        }
        PlayerAccount account = this.getOrCreateAccount(player);
        double oldBalance = account.getBalance();
        account.setBalance(amount);
        if (this.plugin.isFeatureEnabled("transaction-history")) {
            Transaction transaction = new Transaction(null, player.getUniqueId(), amount, Transaction.TransactionType.ADMIN_SET, "Admin set balance from " + oldBalance);
            this.transactionHistory.add(transaction);
        }
        this.saveDataAsync();
        this.logger.info(String.format("\u00a7a[Economy] Set %s's balance to %s%.2f", player.getName(), this.currencySymbol, amount));
        return true;
    }

    public boolean transferBalance(OfflinePlayer from, OfflinePlayer to, double amount) {
        double totalRequired;
        if (amount <= 0.0) {
            return false;
        }
        EconomyTransactionEvent event = new EconomyTransactionEvent(from, to, amount, EconomyTransactionEvent.TransactionType.PLAYER_TRANSFER);
        Bukkit.getPluginManager().callEvent((Event)event);
        if (event.isCancelled()) {
            return false;
        }
        PlayerAccount fromAccount = this.getOrCreateAccount(from);
        PlayerAccount toAccount = this.getOrCreateAccount(to);
        double fee = 0.0;
        if (this.enableTransactionFees && this.transactionFeePercent > 0.0) {
            fee = amount * (this.transactionFeePercent / 100.0);
        }
        if (!fromAccount.hasBalance(totalRequired = amount + fee)) {
            return false;
        }
        fromAccount.removeBalance(totalRequired);
        toAccount.addBalance(amount);
        if (this.plugin.getDiscordIntegration() != null && this.plugin.getDiscordIntegration().isEnabled()) {
            this.plugin.getDiscordIntegration().getNotificationManager().notifyTransactionReceived(to, from, amount);
        }
        if (this.plugin.isFeatureEnabled("transaction-history")) {
            Transaction transaction = new Transaction(from.getUniqueId(), to.getUniqueId(), amount, Transaction.TransactionType.TRANSFER, "Player transfer");
            this.transactionHistory.add(transaction);
            if (fee > 0.0) {
                Transaction feeTransaction = new Transaction(from.getUniqueId(), null, fee, Transaction.TransactionType.FEE, "Transaction fee");
                this.transactionHistory.add(feeTransaction);
            }
        }
        this.saveDataAsync();
        this.logger.info(String.format("\u00a7a[Economy] Transferred %s%.2f from %s to %s (Fee: %s%.2f)", this.currencySymbol, amount, from.getName(), to.getName(), this.currencySymbol, fee));
        return true;
    }

    public double getTransactionFee(double amount) {
        return this.enableTransactionFees && this.transactionFeePercent > 0.0 ? amount * (this.transactionFeePercent / 100.0) : 0.0;
    }

    public boolean isTransactionFeesEnabled() {
        return this.enableTransactionFees;
    }

    public List<Transaction> getPlayerTransactions(UUID playerId, int limit) {
        return this.transactionHistory.stream().filter(t -> playerId.equals(t.getFromPlayer()) || playerId.equals(t.getToPlayer())).sorted((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp())).limit(limit).collect(Collectors.toList());
    }

    public String formatBalance(double amount) {
        return String.format("%s%.2f", this.currencySymbol, amount);
    }

    public String getCurrencyName() {
        return this.currencyName;
    }

    public String getCurrencySymbol() {
        return this.currencySymbol;
    }

    public CompletableFuture<Void> saveDataAsync() {
        return CompletableFuture.runAsync(() -> {
            try {
                this.saveData();
                this.saveTransactions();
            }
            catch (Exception var2) {
                this.logger.severe("\u00a7c[Economy] Error saving data: " + var2.getMessage());
                var2.printStackTrace();
            }
        });
    }

    public void saveData() {
        try {
            JSONObject data = new JSONObject();
            JSONArray accountsArray = new JSONArray();
            for (PlayerAccount account : this.accounts.values()) {
                accountsArray.put((Object)account.toJSON());
            }
            data.put("accounts", (Object)accountsArray);
            data.put("version", (Object)"2.0");
            data.put("lastSaved", System.currentTimeMillis());
            FileWriter writer = new FileWriter(this.dataFile);
            writer.write(data.toString(2));
            writer.close();
        }
        catch (IOException var5) {
            this.logger.severe("\u00a7c[Economy] Error saving data: " + var5.getMessage());
            var5.printStackTrace();
        }
    }

    private void saveTransactions() {
        if (this.plugin.isFeatureEnabled("transaction-history")) {
            try {
                JSONObject data = new JSONObject();
                JSONArray transactionsArray = new JSONArray();
                for (int i = Math.max(0, this.transactionHistory.size() - 1000); i < this.transactionHistory.size(); ++i) {
                    transactionsArray.put((Object)this.transactionHistory.get(i).toJSON());
                }
                data.put("transactions", (Object)transactionsArray);
                data.put("version", (Object)"2.0");
                data.put("lastSaved", System.currentTimeMillis());
                FileWriter writer = new FileWriter(this.transactionsFile);
                writer.write(data.toString(2));
                writer.close();
            }
            catch (IOException var5) {
                this.logger.severe("\u00a7c[Economy] Error saving transactions: " + var5.getMessage());
                var5.printStackTrace();
            }
        }
    }

    public void loadData() {
        if (!this.dataFile.exists()) {
            this.logger.info("\u00a7e[Economy] Data file not found, creating a new one...");
            this.saveData();
        } else {
            try {
                String content = new String(Files.readAllBytes(this.dataFile.toPath()));
                JSONObject data = new JSONObject(content);
                if (data.has("accounts")) {
                    JSONArray accountsArray = data.getJSONArray("accounts");
                    for (int i = 0; i < accountsArray.length(); ++i) {
                        JSONObject accountJson = accountsArray.getJSONObject(i);
                        PlayerAccount account = PlayerAccount.fromJSON(accountJson);
                        this.accounts.put(account.getPlayerId(), account);
                    }
                    this.logger.info(String.format("\u00a7a[Economy] Loaded %d accounts from the data file", this.accounts.size()));
                }
            }
            catch (Exception var7) {
                this.logger.severe("\u00a7c[Economy] Error loading data: " + var7.getMessage());
                var7.printStackTrace();
            }
        }
    }

    private void loadTransactions() {
        if (this.plugin.isFeatureEnabled("transaction-history")) {
            if (!this.transactionsFile.exists()) {
                this.logger.info("\u00a7e[Economy] Transaction file not found, creating a new one...");
                this.saveTransactions();
            } else {
                try {
                    String content = new String(Files.readAllBytes(this.transactionsFile.toPath()));
                    JSONObject data = new JSONObject(content);
                    if (data.has("transactions")) {
                        JSONArray transactionsArray = data.getJSONArray("transactions");
                        for (int i = 0; i < transactionsArray.length(); ++i) {
                            JSONObject transactionJson = transactionsArray.getJSONObject(i);
                            Transaction transaction = Transaction.fromJSON(transactionJson);
                            this.transactionHistory.add(transaction);
                        }
                        this.logger.info(String.format("\u00a7a[Economy] Loaded %d transactions from history", this.transactionHistory.size()));
                    }
                }
                catch (Exception var7) {
                    this.logger.severe("\u00a7c[Economy] Error loading transactions: " + var7.getMessage());
                    var7.printStackTrace();
                }
            }
        }
    }

    public void saveAllData() {
        this.saveData();
        this.saveTransactions();
        this.logger.info("\u00a7a[Economy] All data has been saved!");
    }

    public int getTotalAccounts() {
        return this.accounts.size();
    }

    public double getTotalMoney() {
        return this.accounts.values().stream().mapToDouble(PlayerAccount::getBalance).sum();
    }

    public List<PlayerAccount> getTopAccounts(int count) {
        return this.accounts.values().stream().sorted((a, b) -> Double.compare(b.getBalance(), a.getBalance())).limit(count).collect(Collectors.toList());
    }
}
