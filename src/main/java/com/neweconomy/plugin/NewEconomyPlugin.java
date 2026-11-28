/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin;

import com.neweconomy.plugin.commands.AdminEconomyCommand;
import com.neweconomy.plugin.commands.BalanceCommand;
import com.neweconomy.plugin.commands.BankCommand;
import com.neweconomy.plugin.commands.BountyCommand;
import com.neweconomy.plugin.commands.CheckCommand;
import com.neweconomy.plugin.commands.CoinflipCommand;
import com.neweconomy.plugin.commands.DailyCommand;
import com.neweconomy.plugin.commands.EconomyCommand;
import com.neweconomy.plugin.commands.FineCommand;
import com.neweconomy.plugin.commands.HistoryCommand;
import com.neweconomy.plugin.commands.LinkDiscordCommand;
import com.neweconomy.plugin.commands.LoanCommand;
import com.neweconomy.plugin.commands.LotteryCommand;
import com.neweconomy.plugin.commands.PayCommand;
import com.neweconomy.plugin.commands.RequestCommand;
import com.neweconomy.plugin.discord.DiscordAccountLinker;
import com.neweconomy.plugin.discord.DiscordIntegration;
import com.neweconomy.plugin.economy.BountyManager;
import com.neweconomy.plugin.economy.CheckManager;
import com.neweconomy.plugin.economy.CoinflipManager;
import com.neweconomy.plugin.economy.EconomyManager;
import com.neweconomy.plugin.economy.FineManager;
import com.neweconomy.plugin.economy.LotteryManager;
import com.neweconomy.plugin.listeners.PlayerJoinListener;
import com.neweconomy.plugin.vault.VaultHookLoader;
import java.util.logging.Logger;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public class NewEconomyPlugin
extends JavaPlugin {
    private static NewEconomyPlugin instance;
    private EconomyManager economyManager;
    private VaultHookLoader vaultHookLoader;
    private DiscordIntegration discordIntegration;
    private DiscordAccountLinker discordAccountLinker;
    private Logger logger;
    private LotteryManager lotteryManager;
    private BountyManager bountyManager;
    private CheckManager checkManager;
    private CoinflipManager coinflipManager;
    private FineManager fineManager;

    public void onEnable() {
        instance = this;
        this.logger = this.getLogger();
        this.saveDefaultConfig();
        this.economyManager = new EconomyManager(this);
        this.vaultHookLoader = new VaultHookLoader((Plugin)this, this.economyManager, this.logger);
        this.vaultHookLoader.load();
        this.discordAccountLinker = new DiscordAccountLinker(this.getDataFolder(), this.logger);
        this.discordIntegration = new DiscordIntegration(this, this.discordAccountLinker);
        this.initializeFeatureManagers();
        this.registerCommands();
        this.registerEvents();
        this.logger.info("\u00a7a[New Economy] Plugin v5.1.0 loaded successfully!");
        if (this.vaultHookLoader.isVaultEnabled()) {
            this.logger.info("\u00a7a[New Economy] Vault integration enabled!");
        } else {
            this.logger.warning("\u00a7e[New Economy] Vault not found - standalone economy is running!");
        }
        if (this.discordIntegration.isEnabled()) {
            this.logger.info("\u00a7a[New Economy] Discord integration enabled!");
        }
        this.logEnabledFeatures();
    }

    private void initializeFeatureManagers() {
        if (this.isFeatureEnabled("lottery-system")) {
            this.lotteryManager = new LotteryManager(this);
            this.logger.info("\u00a7a[New Economy] Lottery system initialized!");
        }
        if (this.isFeatureEnabled("bounty-system")) {
            this.bountyManager = new BountyManager(this);
            this.logger.info("\u00a7a[New Economy] Bounty system initialized!");
        }
        if (this.isFeatureEnabled("check-system")) {
            this.checkManager = new CheckManager(this);
            this.logger.info("\u00a7a[New Economy] Check system initialized!");
        }
        if (this.isFeatureEnabled("coinflip-system")) {
            this.coinflipManager = new CoinflipManager(this);
            this.logger.info("\u00a7a[New Economy] Coinflip system initialized!");
        }
        if (this.isFeatureEnabled("fine-system")) {
            this.fineManager = new FineManager(this);
            this.logger.info("\u00a7a[New Economy] Fine system initialized!");
        }
    }

    private void logEnabledFeatures() {
        StringBuilder features = new StringBuilder("\u00a7a[New Economy] Active features: ");
        int count = 0;
        if (this.isFeatureEnabled("transaction-history")) {
            features.append("History");
            ++count;
        }
        if (this.isFeatureEnabled("bank-system")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Bank");
            ++count;
        }
        if (this.isFeatureEnabled("loan-system")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Loans");
            ++count;
        }
        if (this.isFeatureEnabled("daily-rewards")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Daily Rewards");
            ++count;
        }
        if (this.isFeatureEnabled("achievements")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Achievements");
            ++count;
        }
        if (this.isFeatureEnabled("payment-requests")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Requests");
            ++count;
        }
        if (this.isFeatureEnabled("lottery-system")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Lottery");
            ++count;
        }
        if (this.isFeatureEnabled("bounty-system")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Bounties");
            ++count;
        }
        if (this.isFeatureEnabled("check-system")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Checks");
            ++count;
        }
        if (this.isFeatureEnabled("coinflip-system")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Coinflip");
            ++count;
        }
        if (this.isFeatureEnabled("fine-system")) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Fines");
            ++count;
        }
        if (this.discordIntegration.isEnabled()) {
            if (count > 0) {
                features.append(", ");
            }
            features.append("Discord");
            ++count;
        }
        if (count > 0) {
            this.logger.info(features.toString());
        } else {
            this.logger.info("\u00a7e[New Economy] Only essential features are active");
        }
    }

    public void onDisable() {
        if (this.economyManager != null) {
            this.economyManager.saveAllData();
        }
        if (this.lotteryManager != null) {
            this.lotteryManager.shutdown();
        }
        if (this.bountyManager != null) {
            this.bountyManager.shutdown();
        }
        if (this.checkManager != null) {
            this.checkManager.shutdown();
        }
        if (this.coinflipManager != null) {
            this.coinflipManager.shutdown();
        }
        if (this.fineManager != null) {
            this.fineManager.shutdown();
        }
        if (this.vaultHookLoader != null) {
            this.vaultHookLoader.unload();
        }
        if (this.discordIntegration != null) {
            this.discordIntegration.shutdown();
        }
        this.logger.info("\u00a7c[New Economy] Plugin unloaded!");
    }

    private void registerCommands() {
        if (this.getCommand("economy") != null) {
            this.getCommand("economy").setExecutor((CommandExecutor)new EconomyCommand(this));
            this.getCommand("economy").setTabCompleter((TabCompleter)new EconomyCommand(this));
        }
        if (this.getCommand("balance") != null) {
            this.getCommand("balance").setExecutor((CommandExecutor)new BalanceCommand(this));
            this.getCommand("balance").setTabCompleter((TabCompleter)new BalanceCommand(this));
        }
        if (this.getCommand("pay") != null) {
            this.getCommand("pay").setExecutor((CommandExecutor)new PayCommand(this));
            this.getCommand("pay").setTabCompleter((TabCompleter)new PayCommand(this));
        }
        if (this.getCommand("economyadmin") != null) {
            this.getCommand("economyadmin").setExecutor((CommandExecutor)new AdminEconomyCommand(this));
            this.getCommand("economyadmin").setTabCompleter((TabCompleter)new AdminEconomyCommand(this));
        }
        if (this.discordIntegration != null && this.discordIntegration.isEnabled() && this.getCommand("linkdiscord") != null) {
            this.getCommand("linkdiscord").setExecutor((CommandExecutor)new LinkDiscordCommand(this));
            this.getCommand("linkdiscord").setTabCompleter((TabCompleter)new LinkDiscordCommand(this));
        }
        if (this.isFeatureEnabled("transaction-history") && this.getCommand("history") != null) {
            this.getCommand("history").setExecutor((CommandExecutor)new HistoryCommand(this));
            this.getCommand("history").setTabCompleter((TabCompleter)new HistoryCommand(this));
        }
        if (this.isFeatureEnabled("bank-system") && this.getCommand("bank") != null) {
            this.getCommand("bank").setExecutor((CommandExecutor)new BankCommand(this));
            this.getCommand("bank").setTabCompleter((TabCompleter)new BankCommand(this));
        }
        if (this.isFeatureEnabled("loan-system") && this.getCommand("loan") != null) {
            this.getCommand("loan").setExecutor((CommandExecutor)new LoanCommand(this));
            this.getCommand("loan").setTabCompleter((TabCompleter)new LoanCommand(this));
        }
        if (this.isFeatureEnabled("daily-rewards") && this.getCommand("daily") != null) {
            this.getCommand("daily").setExecutor((CommandExecutor)new DailyCommand(this));
        }
        if (this.isFeatureEnabled("payment-requests") && this.getCommand("request") != null) {
            this.getCommand("request").setExecutor((CommandExecutor)new RequestCommand(this));
            this.getCommand("request").setTabCompleter((TabCompleter)new RequestCommand(this));
        }
        if (this.isFeatureEnabled("lottery-system") && this.lotteryManager != null && this.getCommand("lottery") != null) {
            LotteryCommand lotteryCommand = new LotteryCommand(this, this.lotteryManager);
            this.getCommand("lottery").setExecutor((CommandExecutor)lotteryCommand);
            this.getCommand("lottery").setTabCompleter((TabCompleter)lotteryCommand);
        }
        if (this.isFeatureEnabled("bounty-system") && this.bountyManager != null && this.getCommand("bounty") != null) {
            BountyCommand bountyCommand = new BountyCommand(this, this.bountyManager);
            this.getCommand("bounty").setExecutor((CommandExecutor)bountyCommand);
            this.getCommand("bounty").setTabCompleter((TabCompleter)bountyCommand);
        }
        if (this.isFeatureEnabled("check-system") && this.checkManager != null && this.getCommand("check") != null) {
            CheckCommand checkCommand = new CheckCommand(this, this.checkManager);
            this.getCommand("check").setExecutor((CommandExecutor)checkCommand);
            this.getCommand("check").setTabCompleter((TabCompleter)checkCommand);
        }
        if (this.isFeatureEnabled("coinflip-system") && this.coinflipManager != null && this.getCommand("coinflip") != null) {
            CoinflipCommand coinflipCommand = new CoinflipCommand(this, this.coinflipManager);
            this.getCommand("coinflip").setExecutor((CommandExecutor)coinflipCommand);
            this.getCommand("coinflip").setTabCompleter((TabCompleter)coinflipCommand);
        }
        if (this.isFeatureEnabled("fine-system") && this.fineManager != null && this.getCommand("fine") != null) {
            FineCommand fineCommand = new FineCommand(this, this.fineManager);
            this.getCommand("fine").setExecutor((CommandExecutor)fineCommand);
            this.getCommand("fine").setTabCompleter((TabCompleter)fineCommand);
        }
    }

    private void registerEvents() {
        this.getServer().getPluginManager().registerEvents((Listener)new PlayerJoinListener(this), (Plugin)this);
    }

    public boolean isFeatureEnabled(String featureName) {
        if (this.getConfig().contains("features." + featureName)) {
            return this.getConfig().getBoolean("features." + featureName, true);
        }
        switch (featureName) {
            case "bank-system": {
                return this.getConfig().getBoolean("bank.enabled", true);
            }
            case "loan-system": {
                return this.getConfig().getBoolean("loans.enabled", true);
            }
            case "daily-rewards": {
                return this.getConfig().getBoolean("daily-rewards.enabled", true);
            }
            case "achievements": {
                return this.getConfig().getBoolean("achievements.enabled", true);
            }
            case "payment-requests": {
                return this.getConfig().getBoolean("payment-requests.enabled", true);
            }
            case "transaction-history": {
                return true;
            }
            case "lottery-system": {
                return this.getConfig().getBoolean("lottery.enabled", true);
            }
            case "bounty-system": {
                return this.getConfig().getBoolean("bounty.enabled", true);
            }
            case "check-system": {
                return this.getConfig().getBoolean("checks.enabled", true);
            }
            case "coinflip-system": {
                return this.getConfig().getBoolean("coinflip.enabled", true);
            }
            case "fine-system": {
                return this.getConfig().getBoolean("fines.enabled", true);
            }
        }
        return true;
    }

    public static NewEconomyPlugin getInstance() {
        return instance;
    }

    public EconomyManager getEconomyManager() {
        return this.economyManager;
    }

    public VaultHookLoader getVaultHookLoader() {
        return this.vaultHookLoader;
    }

    public boolean isVaultEnabled() {
        return this.vaultHookLoader != null && this.vaultHookLoader.isVaultEnabled();
    }

    public DiscordIntegration getDiscordIntegration() {
        return this.discordIntegration;
    }

    public DiscordAccountLinker getDiscordAccountLinker() {
        return this.discordAccountLinker;
    }

    public LotteryManager getLotteryManager() {
        return this.lotteryManager;
    }

    public BountyManager getBountyManager() {
        return this.bountyManager;
    }

    public CheckManager getCheckManager() {
        return this.checkManager;
    }

    public CoinflipManager getCoinflipManager() {
        return this.coinflipManager;
    }

    public FineManager getFineManager() {
        return this.fineManager;
    }
}
