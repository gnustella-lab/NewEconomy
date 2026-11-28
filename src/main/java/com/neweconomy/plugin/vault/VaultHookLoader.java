/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.vault;

import com.neweconomy.plugin.economy.EconomyManager;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.logging.Logger;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;

public class VaultHookLoader {
    private final Plugin plugin;
    private final Logger logger;
    private final EconomyManager economyManager;
    private Object vaultProvider;
    private boolean vaultEnabled;

    public VaultHookLoader(Plugin plugin, EconomyManager economyManager, Logger logger) {
        this.plugin = plugin;
        this.economyManager = economyManager;
        this.logger = logger;
        this.vaultEnabled = false;
    }

    public void load() {
        if (this.plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            this.logger.info("\u00a7e[New Economy] Vault not installed - standalone economy is running!");
        } else {
            try {
                this.vaultProvider = this.loadVaultProvider();
                if (this.vaultProvider != null) {
                    this.registerVaultProvider();
                    this.vaultEnabled = true;
                    this.logger.info("\u00a7a[New Economy] Vault detected and integrated!");
                }
            }
            catch (Exception var2) {
                this.logger.warning("\u00a7e[New Economy] Error integrating with Vault: " + var2.getMessage());
                this.vaultEnabled = false;
            }
        }
    }

    private Object loadVaultProvider() throws ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
        Class<?> vaultEconomyProviderClass = Class.forName("com.neweconomy.plugin.economy.VaultEconomyProvider");
        Constructor<?> constructor = vaultEconomyProviderClass.getDeclaredConstructor(EconomyManager.class);
        return constructor.newInstance(this.economyManager);
    }

    private void registerVaultProvider() throws ClassNotFoundException {
        try {
            Class<?> economyInterface = Class.forName("net.milkbowl.vault.economy.Economy");
            this.plugin.getServer().getServicesManager().register((Class)economyInterface, this.vaultProvider, this.plugin, ServicePriority.Highest);
        }
        catch (ClassNotFoundException var2) {
            this.logger.warning("Vault Economy class not found at runtime");
            throw var2;
        }
    }

    public void unload() {
        if (this.vaultEnabled && this.vaultProvider != null) {
            try {
                Class<?> economyInterface = Class.forName("net.milkbowl.vault.economy.Economy");
                this.plugin.getServer().getServicesManager().unregister(economyInterface, this.vaultProvider);
            }
            catch (Exception var2) {
                this.logger.warning("Error unregistering Vault: " + var2.getMessage());
            }
        }
    }

    public boolean isVaultEnabled() {
        return this.vaultEnabled;
    }

    public Object getVaultProvider() {
        return this.vaultProvider;
    }
}
