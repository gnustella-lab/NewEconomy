/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.discord;

import com.neweconomy.plugin.NewEconomyPlugin;
import com.neweconomy.plugin.discord.DiscordAccountLinker;
import com.neweconomy.plugin.discord.DiscordAutoLinker;
import com.neweconomy.plugin.discord.DiscordCommandHandler;
import com.neweconomy.plugin.discord.DiscordNotificationManager;
import java.util.logging.Logger;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import net.dv8tion.jda.api.requests.GatewayIntent;

public class DiscordIntegration {
    private final NewEconomyPlugin plugin;
    private final Logger logger;
    private final DiscordAccountLinker accountLinker;
    private final DiscordNotificationManager notificationManager;
    private final DiscordAutoLinker autoLinker;
    private JDA jda;
    private String botToken;
    private long guildID;
    private boolean enabled;

    public DiscordIntegration(NewEconomyPlugin plugin, DiscordAccountLinker accountLinker) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.accountLinker = accountLinker;
        this.notificationManager = new DiscordNotificationManager(plugin, accountLinker);
        this.autoLinker = new DiscordAutoLinker(plugin, accountLinker);
        this.enabled = false;
        this.initializeFromConfig();
    }

    private void initializeFromConfig() {
        if (!this.plugin.getConfig().contains("discord.enabled")) {
            this.enabled = false;
        } else {
            this.enabled = this.plugin.getConfig().getBoolean("discord.enabled", false);
            if (!this.enabled) {
                this.logger.info("[NewEconomy] Discord disabled in config");
            } else {
                this.botToken = this.plugin.getConfig().getString("discord.bot-token", "");
                this.guildID = this.plugin.getConfig().getLong("discord.guild-id", 0L);
                if (!this.botToken.isEmpty() && !this.botToken.equals("YOUR_DISCORD_BOT_TOKEN_HERE") && this.guildID != 0L) {
                    this.setupJDA();
                } else {
                    this.logger.warning("[NewEconomy] Discord token or Guild ID not configured!");
                    this.enabled = false;
                }
            }
        }
    }

    private void setupJDA() {
        try {
            this.jda = JDABuilder.createDefault((String)this.botToken).enableIntents(GatewayIntent.DIRECT_MESSAGES, new GatewayIntent[]{GatewayIntent.MESSAGE_CONTENT, GatewayIntent.GUILD_MESSAGES, GatewayIntent.GUILD_MEMBERS}).addEventListeners(new Object[]{new DiscordCommandHandler(this.plugin, this.accountLinker, this.notificationManager, this.autoLinker)}).build();
            this.jda.awaitReady();
            this.notificationManager.setJDA(this.jda);
            this.registerSlashCommands();
            this.logger.info("[NewEconomy] Discord bot connected successfully!");
            this.logger.info("[NewEconomy] Discord commands registered - full integration active!");
        }
        catch (InterruptedException var2) {
            this.logger.severe("[NewEconomy] Error connecting Discord bot: " + var2.getMessage());
            this.enabled = false;
        }
        catch (Exception var3) {
            this.logger.severe("[NewEconomy] Error initializing Discord integration: " + var3.getMessage());
            var3.printStackTrace();
            this.enabled = false;
        }
    }

    private void registerSlashCommands() {
        try {
            this.jda.updateCommands().addCommands(new CommandData[]{Commands.slash((String)"saldo", (String)"Check your balance on the Minecraft server"), Commands.slash((String)"pagar", (String)"Send money to another player").addOption(OptionType.USER, "usuario", "Player's Discord username", true).addOption(OptionType.NUMBER, "valor", "Amount to send", true), Commands.slash((String)"vincular", (String)"Link your Discord account with your Minecraft account").addOption(OptionType.STRING, "codigo", "Linking code generated in /linkdiscord", true), Commands.slash((String)"historico", (String)"View your transaction history").addOption(OptionType.INTEGER, "pagina", "Page number", false), Commands.slash((String)"top", (String)"View the ranking of the richest players").addOption(OptionType.INTEGER, "pagina", "Page number", false), Commands.slash((String)"stats", (String)"View your economy statistics"), Commands.slash((String)"banco", (String)"Banking system commands").addSubcommands(new SubcommandData[]{new SubcommandData("depositar", "Deposit money in the bank").addOption(OptionType.NUMBER, "valor", "Amount to deposit", true), new SubcommandData("sacar", "Withdraw money from the bank").addOption(OptionType.NUMBER, "valor", "Amount to withdraw", true), new SubcommandData("info", "View your bank account information")}), Commands.slash((String)"emprestimo", (String)"Loan system commands").addSubcommands(new SubcommandData[]{new SubcommandData("pegar", "Take out a loan").addOption(OptionType.NUMBER, "valor", "Loan amount", true), new SubcommandData("pagar", "Pay your loan").addOption(OptionType.NUMBER, "valor", "Amount to pay", true), new SubcommandData("info", "View your loan information")}), Commands.slash((String)"diario", (String)"Collect your daily reward"), Commands.slash((String)"conquistas", (String)"View your unlocked achievements"), Commands.slash((String)"solicitar", (String)"Payment request commands").addSubcommands(new SubcommandData[]{new SubcommandData("criar", "Create a payment request").addOption(OptionType.STRING, "usuario", "Player who must pay", true).addOption(OptionType.NUMBER, "valor", "Requested amount", true).addOption(OptionType.STRING, "motivo", "Request reason", false), new SubcommandData("aceitar", "Accept a payment request").addOption(OptionType.STRING, "id", "Request ID", true), new SubcommandData("recusar", "Decline a payment request").addOption(OptionType.STRING, "id", "Request ID", true), new SubcommandData("listar", "List your pending requests")}), Commands.slash((String)"ecoadmin", (String)"Administrative economy commands").addSubcommands(new SubcommandData[]{new SubcommandData("dar", "Give money to a player").addOption(OptionType.STRING, "usuario", "Player name", true).addOption(OptionType.NUMBER, "valor", "Amount to give", true), new SubcommandData("remover", "Remove money from a player").addOption(OptionType.STRING, "usuario", "Player name", true).addOption(OptionType.NUMBER, "valor", "Amount to remove", true), new SubcommandData("definir", "Set a player's balance").addOption(OptionType.STRING, "usuario", "Player name", true).addOption(OptionType.NUMBER, "valor", "New balance", true), new SubcommandData("reset", "Reset a player's account").addOption(OptionType.STRING, "usuario", "Player name", true), new SubcommandData("reload", "Reload the plugin settings")})}).queue(success -> this.logger.info("[NewEconomy] Discord commands registered successfully!"), error -> this.logger.severe("[NewEconomy] Error registering Discord commands: " + error.getMessage()));
        }
        catch (Exception var2) {
            this.logger.severe("[NewEconomy] Error registering Discord commands: " + var2.getMessage());
            var2.printStackTrace();
        }
    }

    public void shutdown() {
        if (this.jda != null) {
            this.jda.shutdown();
            this.logger.info("[NewEconomy] Discord bot disconnected");
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public JDA getJDA() {
        return this.jda;
    }

    public DiscordAccountLinker getAccountLinker() {
        return this.accountLinker;
    }

    public DiscordNotificationManager getNotificationManager() {
        return this.notificationManager;
    }
}
