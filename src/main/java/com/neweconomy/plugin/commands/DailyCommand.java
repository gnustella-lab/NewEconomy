/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.commands;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.PlayerAccount;
import com.neweconomy.plugin.economy.EconomyManager;
import java.util.concurrent.TimeUnit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class DailyCommand
implements CommandExecutor {
    private final NewEconomyPlugin plugin;
    private final EconomyManager economyManager;
    private final double baseReward;
    private final double streakBonus;

    public DailyCommand(NewEconomyPlugin plugin) {
        this.plugin = plugin;
        this.economyManager = plugin.getEconomyManager();
        this.baseReward = plugin.getConfig().getDouble("daily-rewards.base-amount", 100.0);
        this.streakBonus = plugin.getConfig().getDouble("daily-rewards.streak-bonus", 10.0);
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player)sender;
        PlayerAccount account = this.economyManager.getOrCreateAccount((OfflinePlayer)player);
        long currentTime = System.currentTimeMillis();
        long lastReward = account.getLastDailyReward();
        long timeSinceLastReward = currentTime - lastReward;
        long hoursSinceLastReward = TimeUnit.MILLISECONDS.toHours(timeSinceLastReward);
        if (lastReward > 0L && hoursSinceLastReward < 24L) {
            long hoursRemaining = 24L - hoursSinceLastReward;
            long minutesRemaining = TimeUnit.MILLISECONDS.toMinutes(timeSinceLastReward) % 60L;
            player.sendMessage("\u00a78\u00a7m                                           ");
            player.sendMessage("\u00a7c\u00a7l\u2716 REWARD ALREADY COLLECTED");
            player.sendMessage("");
            player.sendMessage("  \u00a77You have already collected your daily reward!");
            player.sendMessage("  \u00a77Come back in: \u00a7e" + hoursRemaining + "h " + (60L - minutesRemaining) + "m");
            player.sendMessage("");
            player.sendMessage("  \u00a77Current streak: \u00a7a" + account.getLoginStreak() + " days");
            player.sendMessage("\u00a78\u00a7m                                           ");
            return true;
        }
        if (lastReward > 0L && hoursSinceLastReward <= 48L) {
            account.incrementLoginStreak();
        } else if (lastReward > 0L) {
            account.resetLoginStreak();
            account.setLoginStreak(1);
        } else {
            account.setLoginStreak(1);
        }
        int streak = account.getLoginStreak();
        double reward = this.baseReward + (double)streak * this.streakBonus;
        account.addBalance(reward);
        account.setLastDailyReward(currentTime);
        this.economyManager.saveDataAsync();
        player.sendMessage("\u00a78\u00a7m                                           ");
        player.sendMessage("\u00a7a\u00a7l\u2713 DAILY REWARD COLLECTED!");
        player.sendMessage("");
        player.sendMessage("  \u00a77Base reward: \u00a7e" + this.economyManager.formatBalance(this.baseReward));
        String var10001 = this.economyManager.formatBalance((double)streak * this.streakBonus);
        player.sendMessage("  \u00a77Streak bonus: \u00a7a" + var10001);
        var10001 = this.economyManager.formatBalance(reward);
        player.sendMessage("  \u00a77Total received: \u00a76\u00a7l" + var10001);
        player.sendMessage("");
        player.sendMessage("  \u00a77Current streak: \u00a7a\u00a7l" + streak + " days");
        player.sendMessage("  \u00a77Next bonus: \u00a7e+" + this.economyManager.formatBalance(this.streakBonus));
        player.sendMessage("");
        player.sendMessage("  \u00a77Come back tomorrow to keep your streak!");
        player.sendMessage("\u00a78\u00a7m                                           ");
        var10001 = this.economyManager.formatBalance(reward);
        player.sendActionBar("\u00a7a\u2713 Daily reward: " + var10001 + " \u00a77(Streak: " + streak + ")");
        return true;
    }
}
