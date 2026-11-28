/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.data;

import java.util.UUID;
import org.json.JSONObject;

public class Transaction {
    private final UUID transactionId = UUID.randomUUID();
    private final UUID fromPlayer;
    private final UUID toPlayer;
    private final double amount;
    private final TransactionType type;
    private final long timestamp;
    private final String reason;

    public Transaction(UUID fromPlayer, UUID toPlayer, double amount, TransactionType type, String reason) {
        this.fromPlayer = fromPlayer;
        this.toPlayer = toPlayer;
        this.amount = amount;
        this.type = type;
        this.timestamp = System.currentTimeMillis();
        this.reason = reason;
    }

    public UUID getTransactionId() {
        return this.transactionId;
    }

    public UUID getFromPlayer() {
        return this.fromPlayer;
    }

    public UUID getToPlayer() {
        return this.toPlayer;
    }

    public double getAmount() {
        return this.amount;
    }

    public TransactionType getType() {
        return this.type;
    }

    public long getTimestamp() {
        return this.timestamp;
    }

    public String getReason() {
        return this.reason;
    }

    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("transactionId", (Object)this.transactionId.toString());
        json.put("fromPlayer", (Object)(this.fromPlayer != null ? this.fromPlayer.toString() : "SYSTEM"));
        json.put("toPlayer", (Object)(this.toPlayer != null ? this.toPlayer.toString() : "SYSTEM"));
        json.put("amount", this.amount);
        json.put("type", (Object)this.type.name());
        json.put("timestamp", this.timestamp);
        json.put("reason", (Object)(this.reason != null ? this.reason : ""));
        return json;
    }

    public static Transaction fromJSON(JSONObject json) {
        UUID fromPlayer = json.getString("fromPlayer").equals("SYSTEM") ? null : UUID.fromString(json.getString("fromPlayer"));
        UUID toPlayer = json.getString("toPlayer").equals("SYSTEM") ? null : UUID.fromString(json.getString("toPlayer"));
        double amount = json.getDouble("amount");
        TransactionType type = TransactionType.valueOf(json.getString("type"));
        String reason = json.optString("reason", "");
        Transaction transaction = new Transaction(fromPlayer, toPlayer, amount, type, reason);
        return transaction;
    }

    public enum TransactionType {
        TRANSFER,
        ADMIN_ADD,
        ADMIN_REMOVE,
        ADMIN_SET,
        INTEREST,
        FEE
    }
}
