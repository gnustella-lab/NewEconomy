/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.economy;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.Check;
import com.neweconomy.plugin.economy.EconomyManager;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.json.JSONArray;
import org.json.JSONObject;

public class CheckManager {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final EconomyManager economyManager;
    private final File checksFile;
    private final Map<UUID, Check> checks;
    private final Map<UUID, List<UUID>> playerChecks;
    private final double minCheckAmount;
    private final double maxCheckAmount;
    private final double checkFee;
    private final long checkExpirationDays;
    private final Material checkMaterial;

    public CheckManager(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.economyManager = plugin.getEconomyManager();
        this.checksFile = new File(plugin.getDataFolder(), "checks.json");
        this.checks = new ConcurrentHashMap<UUID, Check>();
        this.playerChecks = new ConcurrentHashMap<UUID, List<UUID>>();
        this.minCheckAmount = plugin.getConfig().getDouble("checks.min-amount", 10.0);
        this.maxCheckAmount = plugin.getConfig().getDouble("checks.max-amount", 100000.0);
        this.checkFee = plugin.getConfig().getDouble("checks.fee-percent", 1.0);
        this.checkExpirationDays = plugin.getConfig().getLong("checks.expiration-days", 30L);
        String materialName = plugin.getConfig().getString("checks.material", "PAPER");
        Material mat = Material.getMaterial((String)materialName.toUpperCase());
        this.checkMaterial = mat != null ? mat : Material.PAPER;
        this.loadData();
        this.startExpirationChecker();
        this.logger.info("\u00a7a[Check] Check system initialized!");
    }

    private void startExpirationChecker() {
        Bukkit.getScheduler().runTaskTimerAsynchronously((Plugin)this.plugin, () -> {
            Check check;
            long currentTime = System.currentTimeMillis();
            ArrayList<UUID> toExpire = new ArrayList<UUID>();
            for (Map.Entry<UUID, Check> entry : this.checks.entrySet()) {
                check = entry.getValue();
                if (!check.isValid() || !check.isExpired(this.checkExpirationDays)) continue;
                toExpire.add(entry.getKey());
            }
            for (UUID checkId : toExpire) {
                check = this.checks.get(checkId);
                if (check == null) continue;
                check.setCancelled(true);
                double refundAmount = check.getAmount() * (1.0 - this.checkFee / 100.0);
                this.economyManager.addBalance(Bukkit.getOfflinePlayer((UUID)check.getIssuerId()), refundAmount);
                Player issuer = Bukkit.getPlayer((UUID)check.getIssuerId());
                if (issuer == null) continue;
                issuer.sendMessage("\u00a7e\u00a7l[Check] \u00a7eYour check for \u00a7f" + this.economyManager.formatBalance(check.getAmount()) + " \u00a7eexpired. Refund: \u00a7a" + this.economyManager.formatBalance(refundAmount));
            }
            if (!toExpire.isEmpty()) {
                this.saveDataAsync();
            }
        }, 36000L, 36000L);
    }

    public Check createCheck(Player issuer, double amount, String memo) {
        if (amount < this.minCheckAmount) {
            issuer.sendMessage("\u00a7c\u00a7l[Check] \u00a7cThe minimum value is " + this.economyManager.formatBalance(this.minCheckAmount));
            return null;
        }
        if (amount > this.maxCheckAmount) {
            issuer.sendMessage("\u00a7c\u00a7l[Check] \u00a7cThe maximum value is " + this.economyManager.formatBalance(this.maxCheckAmount));
            return null;
        }
        double fee = amount * (this.checkFee / 100.0);
        double totalCost = amount + fee;
        if (!this.economyManager.hasBalance((OfflinePlayer)issuer, totalCost)) {
            issuer.sendMessage("\u00a7c\u00a7l[Check] \u00a7cYou don't have enough balance!");
            issuer.sendMessage("\u00a77Required: \u00a7e" + this.economyManager.formatBalance(totalCost) + " \u00a77(Amount + Fee of " + this.checkFee + "%)");
            return null;
        }
        this.economyManager.removeBalance((OfflinePlayer)issuer, totalCost);
        Check check = new Check(issuer.getUniqueId(), issuer.getName(), amount, memo != null ? memo : "");
        this.checks.put(check.getCheckId(), check);
        this.playerChecks.computeIfAbsent(issuer.getUniqueId(), k -> new ArrayList()).add(check.getCheckId());
        ItemStack checkItem = this.createCheckItem(check);
        if (issuer.getInventory().firstEmpty() != -1) {
            issuer.getInventory().addItem(new ItemStack[]{checkItem});
        } else {
            issuer.getWorld().dropItem(issuer.getLocation(), checkItem);
            issuer.sendMessage("\u00a7e\u00a7l[Check] \u00a7eYour inventory is full! The check was dropped on the ground.");
        }
        issuer.sendMessage("");
        issuer.sendMessage("\u00a78\u00a7m                                           ");
        issuer.sendMessage("\u00a7a\u00a7l   \u2713 CHECK ISSUED SUCCESSFULLY");
        issuer.sendMessage("");
        issuer.sendMessage("  \u00a77Code: \u00a7e" + check.getCheckCode());
        issuer.sendMessage("  \u00a77Amount: \u00a7a" + this.economyManager.formatBalance(amount));
        if (fee > 0.0) {
            issuer.sendMessage("  \u00a77Fee: \u00a7c" + this.economyManager.formatBalance(fee));
        }
        if (memo != null && !memo.isEmpty()) {
            issuer.sendMessage("  \u00a77Memo: \u00a7f" + memo);
        }
        issuer.sendMessage("");
        issuer.sendMessage("  \u00a77Use \u00a7e/check cash <code> \u00a77to receive");
        issuer.sendMessage("\u00a78\u00a7m                                           ");
        this.saveDataAsync();
        return check;
    }

    public ItemStack createCheckItem(Check check) {
        ItemStack item = new ItemStack(this.checkMaterial, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("\u00a7a\u00a7lCheck \u00a77- \u00a7e" + this.economyManager.formatBalance(check.getAmount()));
            List<String> lore = new ArrayList<String>();
            lore.add("\u00a78\u00a7m                              ");
            lore.add("");
            lore.add("\u00a77Code: \u00a7e" + check.getCheckCode());
            lore.add("\u00a77Amount: \u00a7a" + this.economyManager.formatBalance(check.getAmount()));
            lore.add("\u00a77Issued by: \u00a7f" + check.getIssuerName());
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
            lore.add("\u00a77Date: \u00a7f" + sdf.format(new Date(check.getCreatedTime())));
            if (check.getMemo() != null && !check.getMemo().isEmpty()) {
                lore.add("\u00a77Memo: \u00a7f" + check.getMemo());
            }
            lore.add("");
            lore.add("\u00a78\u00a7m                              ");
            lore.add("");
            lore.add("\u00a7e\u00a7oUse /check cash " + check.getCheckCode());
            lore.add("\u00a7e\u00a7oto receive the amount");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean cashCheck(Player player, String checkCode) {
        Check check = this.findCheckByCode(checkCode);
        if (check == null) {
            player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cCheck not found! Code: \u00a7e" + checkCode);
            return false;
        }
        if (!check.isValid()) {
            if (check.isCashed()) {
                player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cThis check has already been cashed!");
            } else if (check.isCancelled()) {
                player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cThis check was cancelled or expired!");
            }
            return false;
        }
        check.cash(player.getUniqueId(), player.getName());
        this.economyManager.addBalance((OfflinePlayer)player, check.getAmount());
        this.removeCheckItemFromInventory(player, check.getCheckCode());
        player.sendMessage("");
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7a\u00a7l   \u2713 CHECK CASHED SUCCESSFULLY");
        player.sendMessage("");
        player.sendMessage("  \u00a77Code: \u00a7e" + check.getCheckCode());
        player.sendMessage("  \u00a77Amount received: \u00a7a\u00a7l" + this.economyManager.formatBalance(check.getAmount()));
        player.sendMessage("  \u00a77Issued by: \u00a7f" + check.getIssuerName());
        player.sendMessage("");
        player.sendMessage("  \u00a77New balance: \u00a7a" + this.economyManager.formatBalance(this.economyManager.getBalance((OfflinePlayer)player)));
        player.sendMessage("\u00a78\u00a7m                                           ");
        Player issuer = Bukkit.getPlayer((UUID)check.getIssuerId());
        if (issuer != null && !issuer.equals((Object)player)) {
            issuer.sendMessage("\u00a7e\u00a7l[Check] \u00a7f" + player.getName() + " \u00a7ecashed your check for \u00a7a" + this.economyManager.formatBalance(check.getAmount()));
        }
        this.saveDataAsync();
        return true;
    }

    private void removeCheckItemFromInventory(Player player, String checkCode) {
        for (int i = 0; i < player.getInventory().getSize(); ++i) {
            List<String> lore;
            ItemMeta meta;
            ItemStack item = player.getInventory().getItem(i);
            if (item == null || item.getType() != this.checkMaterial || !item.hasItemMeta() || (meta = item.getItemMeta()) == null || !meta.hasLore() || (lore = meta.getLore()) == null) continue;
            for (String line : lore) {
                if (!line.contains(checkCode)) continue;
                player.getInventory().setItem(i, null);
                return;
            }
        }
    }

    public boolean cancelCheck(Player player, String checkCode) {
        Check check = this.findCheckByCode(checkCode);
        if (check == null) {
            player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cCheck not found!");
            return false;
        }
        if (!check.getIssuerId().equals(player.getUniqueId())) {
            player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cOnly the issuer can cancel this check!");
            return false;
        }
        if (!check.isValid()) {
            player.sendMessage("\u00a7c\u00a7l[Check] \u00a7cThis check has already been used or cancelled!");
            return false;
        }
        check.cancel();
        double refundAmount = check.getAmount() * (1.0 - this.checkFee / 100.0);
        this.economyManager.addBalance((OfflinePlayer)player, refundAmount);
        player.sendMessage("\u00a7a\u00a7l[Check] \u00a7aCheck cancelled! Refund: \u00a7e" + this.economyManager.formatBalance(refundAmount));
        this.saveDataAsync();
        return true;
    }

    public Check findCheckByCode(String code) {
        String upperCode = code.toUpperCase();
        for (Check check : this.checks.values()) {
            if (!check.getCheckCode().equals(upperCode)) continue;
            return check;
        }
        return null;
    }

    public Check getCheck(UUID checkId) {
        return this.checks.get(checkId);
    }

    public List<Check> getPlayerIssuedChecks(UUID playerId) {
        List<UUID> checkIds = this.playerChecks.getOrDefault(playerId, new ArrayList<UUID>());
        return checkIds.stream().map(this.checks::get).filter(Objects::nonNull).collect(Collectors.toList());
    }

    public List<Check> getPlayerActiveChecks(UUID playerId) {
        return this.getPlayerIssuedChecks(playerId).stream().filter(Check::isValid).collect(Collectors.toList());
    }

    public List<Check> getAllActiveChecks() {
        return this.checks.values().stream().filter(Check::isValid).collect(Collectors.toList());
    }

    public double getTotalActiveCheckValue() {
        return this.checks.values().stream().filter(Check::isValid).mapToDouble(Check::getAmount).sum();
    }

    public int getActiveCheckCount() {
        return (int)this.checks.values().stream().filter(Check::isValid).count();
    }

    public double getMinCheckAmount() {
        return this.minCheckAmount;
    }

    public double getMaxCheckAmount() {
        return this.maxCheckAmount;
    }

    public double getCheckFee() {
        return this.checkFee;
    }

    public long getCheckExpirationDays() {
        return this.checkExpirationDays;
    }

    public void shutdown() {
        this.saveData();
    }

    public void saveDataAsync() {
        Bukkit.getScheduler().runTaskAsynchronously((Plugin)this.plugin, this::saveData);
    }

    public void saveData() {
        try {
            JSONObject data = new JSONObject();
            JSONArray checksArray = new JSONArray();
            for (Check check : this.checks.values()) {
                checksArray.put((Object)check.toJSON());
            }
            data.put("checks", (Object)checksArray);
            data.put("version", (Object)"1.0");
            data.put("lastSaved", System.currentTimeMillis());
            FileWriter writer = new FileWriter(this.checksFile);
            writer.write(data.toString(2));
            writer.close();
        }
        catch (IOException e) {
            this.logger.severe("\u00a7c[Check] Error saving data: " + e.getMessage());
        }
    }

    public void loadData() {
        if (!this.checksFile.exists()) {
            this.logger.info("\u00a7e[Check] Data file not found, creating a new one...");
            this.saveData();
            return;
        }
        try {
            String content = new String(Files.readAllBytes(this.checksFile.toPath()));
            JSONObject data = new JSONObject(content);
            if (data.has("checks")) {
                JSONArray checksArray = data.getJSONArray("checks");
                for (int i = 0; i < checksArray.length(); ++i) {
                    Check check = Check.fromJSON(checksArray.getJSONObject(i));
                    this.checks.put(check.getCheckId(), check);
                    this.playerChecks.computeIfAbsent(check.getIssuerId(), k -> new ArrayList()).add(check.getCheckId());
                }
            }
            this.logger.info(String.format("\u00a7a[Check] Data loaded: %d checks (%d active)", this.checks.size(), this.getActiveCheckCount()));
        }
        catch (Exception e) {
            this.logger.severe("\u00a7c[Check] Error loading data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void adminCancelCheck(String checkCode) {
        Check check = this.findCheckByCode(checkCode);
        if (check != null && check.isValid()) {
            check.cancel();
            this.saveDataAsync();
        }
    }

    public void adminCashCheck(String checkCode, Player player) {
        Check check = this.findCheckByCode(checkCode);
        if (check != null && check.isValid()) {
            check.cash(player.getUniqueId(), player.getName());
            this.economyManager.addBalance((OfflinePlayer)player, check.getAmount());
            this.saveDataAsync();
        }
    }

    public Check adminCreateCheck(double amount, String memo) {
        Check check = new Check(null, "Console", amount, memo != null ? memo : "Admin check");
        this.checks.put(check.getCheckId(), check);
        this.saveDataAsync();
        return check;
    }

    public void clearExpiredChecks() {
        ArrayList<UUID> toRemove = new ArrayList<UUID>();
        for (Map.Entry<UUID, Check> entry : this.checks.entrySet()) {
            Check check = entry.getValue();
            if (check.isValid()) continue;
            toRemove.add(entry.getKey());
        }
        for (UUID uUID : toRemove) {
            this.checks.remove(uUID);
        }
        for (List list : this.playerChecks.values()) {
            list.removeAll(toRemove);
        }
        this.saveDataAsync();
    }
}
