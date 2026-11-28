/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.listeners;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.data.PlayerAccount;
import com.neweconomy.plugin.economy.EconomyManager;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinListener
implements Listener {
    private final NewEconomyPlugin plugin;

    public PlayerJoinListener(NewEconomyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerAccount account = this.plugin.getEconomyManager().getAccount(player.getUniqueId());
        if (account == null) {
            this.plugin.getEconomyManager().createAccount(player.getUniqueId(), player.getName());
            player.sendMessage("\u00a7a\u00a7l[New Economy] \u00a7aWelcome to the server!");
            EconomyManager economyManager = this.plugin.getEconomyManager();
            FileConfiguration config = this.plugin.getConfig();
            double startingBalance = config.getDouble("economy.starting-balance", 100.0);
            String formattedBalance = economyManager.formatBalance(startingBalance);
            player.sendMessage("\u00a7e\u00a7l\u00bb \u00a7eYou received \u00a7a" + formattedBalance + " \u00a7eas your starting balance!");
            player.sendMessage("\u00a7e\u00a7l\u00bb \u00a7eUse \u00a7b/balance \u00a7eto view your current balance");
            player.sendMessage("\u00a7e\u00a7l\u00bb \u00a7eUse \u00a7b/economy ajuda \u00a7eto view all commands");
        } else {
            account.updateLastSeen();
        }
    }
}
