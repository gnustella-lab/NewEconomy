/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.economy;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.Bounty;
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
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.Plugin;
import org.json.JSONArray;
import org.json.JSONObject;

public class BountyManager
implements Listener {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final EconomyManager economyManager;
    private final File bountyFile;
    private final Map<UUID, Bounty> activeBounties;
    private final List<Bounty> bountyHistory;
    private final double minBountyAmount;
    private final double maxBountyAmount;
    private final double bountyTax;
    private final long bountyExpirationDays;
    private final boolean allowSelfBounty;
    private final boolean announceNewBounty;
    private final boolean announceClaimedBounty;

    public BountyManager(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.economyManager = plugin.getEconomyManager();
        this.bountyFile = new File(plugin.getDataFolder(), "bounties.json");
        this.activeBounties = new ConcurrentHashMap<UUID, Bounty>();
        this.bountyHistory = Collections.synchronizedList(new ArrayList());
        this.minBountyAmount = plugin.getConfig().getDouble("bounty.min-amount", 100.0);
        this.maxBountyAmount = plugin.getConfig().getDouble("bounty.max-amount", 100000.0);
        this.bountyTax = plugin.getConfig().getDouble("bounty.tax-percent", 5.0);
        this.bountyExpirationDays = plugin.getConfig().getLong("bounty.expiration-days", 7L);
        this.allowSelfBounty = plugin.getConfig().getBoolean("bounty.allow-self-bounty", false);
        this.announceNewBounty = plugin.getConfig().getBoolean("bounty.announce-new", true);
        this.announceClaimedBounty = plugin.getConfig().getBoolean("bounty.announce-claimed", true);
        this.loadData();
        Bukkit.getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
        this.startExpirationChecker();
        this.logger.info("\u00a7a[Bounty] Bounty system initialized!");
    }

    private void startExpirationChecker() {
        Bukkit.getScheduler().runTaskTimerAsynchronously((Plugin)this.plugin, () -> {
            long expirationTime = this.bountyExpirationDays * 24L * 60L * 60L * 1000L;
            long currentTime = System.currentTimeMillis();
            ArrayList<UUID> toRemove = new ArrayList<UUID>();
            for (Map.Entry<UUID, Bounty> entry : this.activeBounties.entrySet()) {
                Bounty bounty = entry.getValue();
                if (currentTime - bounty.getCreatedTime() <= expirationTime) continue;
                toRemove.add(entry.getKey());
                Player placer = Bukkit.getPlayer((UUID)bounty.getPlacerId());
                double refundAmount = bounty.getAmount() * (1.0 - this.bountyTax / 100.0);
                if (placer != null) {
                    this.economyManager.addBalance((OfflinePlayer)placer, refundAmount);
                    placer.sendMessage("\u00a7e\u00a7l[Bounty] \u00a7eYour bounty on \u00a7f" + bounty.getTargetName() + " \u00a7eexpired. Refund: \u00a7a" + this.economyManager.formatBalance(refundAmount));
                } else {
                    this.economyManager.addBalance(Bukkit.getOfflinePlayer((UUID)bounty.getPlacerId()), refundAmount);
                }
                this.bountyHistory.add(bounty);
            }
            for (UUID targetId : toRemove) {
                this.activeBounties.remove(targetId);
            }
            if (!toRemove.isEmpty()) {
                this.saveDataAsync();
            }
        }, 6000L, 6000L);
    }

    public boolean placeBounty(Player placer, Player target, double amount, String reason) {
        if (amount < this.minBountyAmount) {
            placer.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cThe minimum value is " + this.economyManager.formatBalance(this.minBountyAmount));
            return false;
        }
        if (amount > this.maxBountyAmount) {
            placer.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cThe maximum value is " + this.economyManager.formatBalance(this.maxBountyAmount));
            return false;
        }
        if (!this.allowSelfBounty && placer.getUniqueId().equals(target.getUniqueId())) {
            placer.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cYou cannot place a bounty on yourself!");
            return false;
        }
        if (!this.economyManager.hasBalance((OfflinePlayer)placer, amount)) {
            placer.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cYou don't have enough balance!");
            return false;
        }
        this.economyManager.removeBalance((OfflinePlayer)placer, amount);
        Bounty existingBounty = this.activeBounties.get(target.getUniqueId());
        if (existingBounty != null) {
            existingBounty.addAmount(amount);
            if (reason != null && !reason.isEmpty()) {
                existingBounty.setReason(reason);
            }
            placer.sendMessage("\u00a7a\u00a7l[Bounty] \u00a7aYou added \u00a7e" + this.economyManager.formatBalance(amount) + " \u00a7ato the bounty on \u00a7f" + target.getName());
            placer.sendMessage("\u00a77New total bounty: \u00a7e" + this.economyManager.formatBalance(existingBounty.getAmount()));
            if (this.announceNewBounty) {
                Bukkit.broadcastMessage((String)("\u00a76\u00a7l[Bounty] \u00a7eThe bounty on \u00a7f" + target.getName() + " \u00a7eincreased to \u00a7a" + this.economyManager.formatBalance(existingBounty.getAmount()) + "\u00a7e!"));
            }
        } else {
            Bounty bounty = new Bounty(placer.getUniqueId(), placer.getName(), target.getUniqueId(), target.getName(), amount, reason != null ? reason : "No reason specified");
            this.activeBounties.put(target.getUniqueId(), bounty);
            placer.sendMessage("\u00a7a\u00a7l[Bounty] \u00a7aBounty of \u00a7e" + this.economyManager.formatBalance(amount) + " \u00a7aplaced on \u00a7f" + target.getName());
            target.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cSomeone placed a bounty of \u00a7e" + this.economyManager.formatBalance(amount) + " \u00a7con you!");
            if (this.announceNewBounty) {
                Bukkit.broadcastMessage((String)("\u00a76\u00a7l[Bounty] \u00a7f" + placer.getName() + " \u00a7eplaced a bounty of \u00a7a" + this.economyManager.formatBalance(amount) + " \u00a7eon \u00a7f" + target.getName() + "\u00a7e!"));
            }
        }
        this.saveDataAsync();
        return true;
    }

    public boolean increaseBounty(Player placer, UUID targetId, double amount) {
        Bounty bounty = this.activeBounties.get(targetId);
        if (bounty == null) {
            placer.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cThis player has no active bounty!");
            return false;
        }
        if (amount < 1.0) {
            placer.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cThe value must be greater than zero!");
            return false;
        }
        if (!this.economyManager.hasBalance((OfflinePlayer)placer, amount)) {
            placer.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7cYou don't have enough balance!");
            return false;
        }
        this.economyManager.removeBalance((OfflinePlayer)placer, amount);
        bounty.addAmount(amount);
        placer.sendMessage("\u00a7a\u00a7l[Bounty] \u00a7aYou added \u00a7e" + this.economyManager.formatBalance(amount) + " \u00a7ato the bounty on \u00a7f" + bounty.getTargetName());
        if (this.announceNewBounty) {
            Bukkit.broadcastMessage((String)("\u00a76\u00a7l[Bounty] \u00a7eThe bounty on \u00a7f" + bounty.getTargetName() + " \u00a7eincreased to \u00a7a" + this.economyManager.formatBalance(bounty.getAmount()) + "\u00a7e!"));
        }
        this.saveDataAsync();
        return true;
    }

    @EventHandler(priority=EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals((Object)victim)) {
            return;
        }
        Bounty bounty = this.activeBounties.get(victim.getUniqueId());
        if (bounty == null) {
            return;
        }
        this.claimBounty(killer, bounty);
    }

    public void claimBounty(Player killer, Bounty bounty) {
        bounty.claim(killer.getUniqueId(), killer.getName());
        double reward = bounty.getAmount() * (1.0 - this.bountyTax / 100.0);
        this.economyManager.addBalance((OfflinePlayer)killer, reward);
        this.activeBounties.remove(bounty.getTargetId());
        this.bountyHistory.add(bounty);
        killer.sendMessage("");
        killer.sendMessage("\u00a78\u00a7m                                           ");
        killer.sendMessage("\u00a76\u00a7l   \ud83d\udcb0 REWARD COLLECTED!");
        killer.sendMessage("");
        killer.sendMessage("  \u00a77Target: \u00a7f" + bounty.getTargetName());
        killer.sendMessage("  \u00a77Reward: \u00a7a" + this.economyManager.formatBalance(reward));
        if (this.bountyTax > 0.0) {
            killer.sendMessage("  \u00a77Fee: \u00a7c" + this.bountyTax + "%");
        }
        killer.sendMessage("\u00a78\u00a7m                                           ");
        Player target = Bukkit.getPlayer((UUID)bounty.getTargetId());
        if (target != null) {
            target.sendMessage("\u00a7c\u00a7l[Bounty] \u00a7f" + killer.getName() + " \u00a7ccollected the bounty that was on you!");
        }
        if (this.announceClaimedBounty) {
            Bukkit.broadcastMessage((String)("\u00a76\u00a7l[Bounty] \u00a7f" + killer.getName() + " \u00a7acollected the bounty of \u00a7e" + this.economyManager.formatBalance(reward) + " \u00a7afor eliminating \u00a7f" + bounty.getTargetName() + "\u00a7a!"));
        }
        this.saveDataAsync();
    }

    public boolean removeBounty(UUID targetId, boolean refund) {
        Bounty bounty = this.activeBounties.remove(targetId);
        if (bounty == null) {
            return false;
        }
        if (refund) {
            double refundAmount = bounty.getAmount() * (1.0 - this.bountyTax / 100.0);
            this.economyManager.addBalance(Bukkit.getOfflinePlayer((UUID)bounty.getPlacerId()), refundAmount);
            Player placer = Bukkit.getPlayer((UUID)bounty.getPlacerId());
            if (placer != null) {
                placer.sendMessage("\u00a7e\u00a7l[Bounty] \u00a7eYour bounty on \u00a7f" + bounty.getTargetName() + " \u00a7ewas removed. Refund: \u00a7a" + this.economyManager.formatBalance(refundAmount));
            }
        }
        this.bountyHistory.add(bounty);
        this.saveDataAsync();
        return true;
    }

    public Bounty getBounty(UUID targetId) {
        return this.activeBounties.get(targetId);
    }

    public boolean hasBounty(UUID targetId) {
        return this.activeBounties.containsKey(targetId);
    }

    public List<Bounty> getActiveBounties() {
        return new ArrayList<Bounty>(this.activeBounties.values());
    }

    public List<Bounty> getTopBounties(int limit) {
        return this.activeBounties.values().stream().sorted((a, b) -> Double.compare(b.getAmount(), a.getAmount())).limit(limit).collect(Collectors.toList());
    }

    public List<Bounty> getPlayerPlacedBounties(UUID playerId) {
        return this.activeBounties.values().stream().filter(b -> b.getPlacerId().equals(playerId)).collect(Collectors.toList());
    }

    public double getTotalBountyPool() {
        return this.activeBounties.values().stream().mapToDouble(Bounty::getAmount).sum();
    }

    public int getActiveBountyCount() {
        return this.activeBounties.size();
    }

    public List<Bounty> getBountyHistory() {
        return new ArrayList<Bounty>(this.bountyHistory);
    }

    public List<Bounty> getPlayerBountyHistory(UUID playerId) {
        return this.bountyHistory.stream().filter(b -> b.getPlacerId().equals(playerId) || b.getTargetId().equals(playerId) || b.getClaimerId() != null && b.getClaimerId().equals(playerId)).collect(Collectors.toList());
    }

    public double getMinBountyAmount() {
        return this.minBountyAmount;
    }

    public double getMaxBountyAmount() {
        return this.maxBountyAmount;
    }

    public double getBountyTax() {
        return this.bountyTax;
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
            JSONArray bountiesArray = new JSONArray();
            for (Bounty bounty : this.activeBounties.values()) {
                bountiesArray.put((Object)bounty.toJSON());
            }
            data.put("activeBounties", (Object)bountiesArray);
            JSONArray historyArray = new JSONArray();
            for (int i = start = Math.max(0, this.bountyHistory.size() - 100); i < this.bountyHistory.size(); ++i) {
                historyArray.put((Object)this.bountyHistory.get(i).toJSON());
            }
            data.put("bountyHistory", (Object)historyArray);
            data.put("version", (Object)"1.0");
            data.put("lastSaved", System.currentTimeMillis());
            FileWriter writer = new FileWriter(this.bountyFile);
            writer.write(data.toString(2));
            writer.close();
        }
        catch (IOException e) {
            this.logger.severe("\u00a7c[Bounty] Error saving data: " + e.getMessage());
        }
    }

    public void loadData() {
        if (!this.bountyFile.exists()) {
            this.logger.info("\u00a7e[Bounty] Data file not found, creating a new one...");
            this.saveData();
            return;
        }
        try {
            Bounty bounty;
            int i;
            String content = new String(Files.readAllBytes(this.bountyFile.toPath()));
            JSONObject data = new JSONObject(content);
            if (data.has("activeBounties")) {
                JSONArray bountiesArray = data.getJSONArray("activeBounties");
                for (i = 0; i < bountiesArray.length(); ++i) {
                    bounty = Bounty.fromJSON(bountiesArray.getJSONObject(i));
                    if (bounty.isClaimed()) continue;
                    this.activeBounties.put(bounty.getTargetId(), bounty);
                }
            }
            if (data.has("bountyHistory")) {
                JSONArray historyArray = data.getJSONArray("bountyHistory");
                for (i = 0; i < historyArray.length(); ++i) {
                    bounty = Bounty.fromJSON(historyArray.getJSONObject(i));
                    this.bountyHistory.add(bounty);
                }
            }
            this.logger.info(String.format("\u00a7a[Bounty] Data loaded: %d active bounties, %d in history", this.activeBounties.size(), this.bountyHistory.size()));
        }
        catch (Exception e) {
            this.logger.severe("\u00a7c[Bounty] Error loading data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void adminRemoveBounty(UUID targetId) {
        this.removeBounty(targetId, false);
    }

    public void adminSetBounty(UUID targetId, String targetName, double amount, String reason) {
        Bounty bounty = this.activeBounties.get(targetId);
        if (bounty != null) {
            bounty.setAmount(amount);
            if (reason != null) {
                bounty.setReason(reason);
            }
        } else {
            bounty = new Bounty(null, "Console", targetId, targetName, amount, reason != null ? reason : "Admin bounty");
            this.activeBounties.put(targetId, bounty);
        }
        this.saveDataAsync();
    }

    public void clearAllBounties(boolean refund) {
        if (refund) {
            for (Bounty bounty : this.activeBounties.values()) {
                double refundAmount = bounty.getAmount() * (1.0 - this.bountyTax / 100.0);
                this.economyManager.addBalance(Bukkit.getOfflinePlayer((UUID)bounty.getPlacerId()), refundAmount);
            }
        }
        this.bountyHistory.addAll(this.activeBounties.values());
        this.activeBounties.clear();
        this.saveDataAsync();
    }
}
