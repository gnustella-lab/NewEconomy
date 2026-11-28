/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.discord;

import java.awt.Color;
import java.time.Instant;
import java.time.temporal.TemporalAccessor;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;

public class DiscordEmbedBuilder {
    private static final Color SUCCESS_COLOR = new Color(46, 204, 113);
    private static final Color ERROR_COLOR = new Color(231, 76, 60);
    private static final Color INFO_COLOR = new Color(52, 152, 219);
    private static final Color WARNING_COLOR = new Color(241, 196, 15);

    public static MessageEmbed success(String title, String description) {
        return new EmbedBuilder().setColor(SUCCESS_COLOR).setTitle("\u2705 " + title).setDescription((CharSequence)description).setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static MessageEmbed error(String title, String description) {
        return new EmbedBuilder().setColor(ERROR_COLOR).setTitle("\u274c " + title).setDescription((CharSequence)description).setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static MessageEmbed info(String title, String description) {
        return new EmbedBuilder().setColor(INFO_COLOR).setTitle("\u2139\ufe0f " + title).setDescription((CharSequence)description).setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static MessageEmbed warning(String title, String description) {
        return new EmbedBuilder().setColor(WARNING_COLOR).setTitle("\u26a0\ufe0f " + title).setDescription((CharSequence)description).setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static EmbedBuilder custom(Color color, String title) {
        return new EmbedBuilder().setColor(color).setTitle(title).setTimestamp((TemporalAccessor)Instant.now());
    }

    public static MessageEmbed transaction(String sender, String receiver, String amount, String fee, String newBalance) {
        return new EmbedBuilder().setColor(SUCCESS_COLOR).setTitle("\ud83d\udcb8 Transaction Completed").addField("Remetente", sender, true).addField("Recipient", receiver, true).addField("Amount", amount, true).addField("Fee", fee, true).addField("New Balance", newBalance, true).setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static MessageEmbed balance(String playerName, String balance, String bankBalance) {
        EmbedBuilder builder = new EmbedBuilder().setColor(INFO_COLOR).setTitle("\ud83d\udcb0 Balance of " + playerName).addField("Carteira", balance, true);
        if (bankBalance != null) {
            builder.addField("Bank", bankBalance, true);
        }
        return builder.setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static EmbedBuilder historyBuilder(String playerName, int page, int totalPages) {
        return new EmbedBuilder().setColor(INFO_COLOR).setTitle("\ud83d\udcdc Transaction History - " + playerName).setFooter("Page " + page + " of " + totalPages).setTimestamp((TemporalAccessor)Instant.now());
    }

    public static MessageEmbed bankInfo(String balance, String interestRate, String nextInterest) {
        return new EmbedBuilder().setColor(INFO_COLOR).setTitle("\ud83c\udfe6 Banking Information").addField("Balance in Bank", balance, false).addField("Interest Rate", interestRate, true).addField("Next Interest", nextInterest, true).setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static MessageEmbed loanInfo(String amount, String interestRate, String totalOwed, String dueDate) {
        return new EmbedBuilder().setColor(WARNING_COLOR).setTitle("\ud83d\udcb3 Loan Information").addField("Loan Amount", amount, true).addField("Interest Rate", interestRate, true).addField("Total Devido", totalOwed, false).addField("Vencimento", dueDate, false).setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static MessageEmbed achievement(String achievementName, String description, String reward) {
        return new EmbedBuilder().setColor(new Color(255, 215, 0)).setTitle("\ud83c\udfc6 Achievement Unlocked!").addField("Nome", achievementName, false).addField("Description", description, false).addField("Reward", reward, false).setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static MessageEmbed dailyReward(String amount, int streak, String nextReward) {
        return new EmbedBuilder().setColor(SUCCESS_COLOR).setTitle("\ud83c\udf81 Daily Reward Collected!").addField("Amount Received", amount, true).addField("Streak", streak + " dias", true).addField("Next Reward", nextReward, false).setTimestamp((TemporalAccessor)Instant.now()).build();
    }

    public static MessageEmbed paymentRequest(String from, String to, String amount, String reason, String requestId) {
        EmbedBuilder builder = new EmbedBuilder().setColor(INFO_COLOR).setTitle("\ud83d\udce8 Payment Request").addField("De", from, true).addField("To", to, true).addField("Amount", amount, true);
        if (reason != null && !reason.isEmpty()) {
            builder.addField("Reason", reason, false);
        }
        builder.addField("Request ID", requestId, false);
        builder.setFooter("Use /request accept " + requestId + " or /request deny " + requestId);
        return builder.setTimestamp((TemporalAccessor)Instant.now()).build();
    }
}
