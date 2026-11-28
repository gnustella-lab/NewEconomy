/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.data;

import java.util.UUID;
import org.json.JSONObject;

public class Check {
    private final UUID checkId;
    private final UUID issuerId;
    private final String issuerName;
    private final double amount;
    private final long createdTime;
    private final String memo;
    private boolean cashed;
    private UUID cashedById;
    private String cashedByName;
    private long cashedTime;
    private boolean cancelled;

    public Check(UUID issuerId, String issuerName, double amount, String memo) {
        this.checkId = UUID.randomUUID();
        this.issuerId = issuerId;
        this.issuerName = issuerName;
        this.amount = amount;
        this.memo = memo;
        this.createdTime = System.currentTimeMillis();
        this.cashed = false;
        this.cashedById = null;
        this.cashedByName = null;
        this.cashedTime = 0L;
        this.cancelled = false;
    }

    public Check(UUID checkId, UUID issuerId, String issuerName, double amount, String memo, long createdTime, boolean cashed, UUID cashedById, String cashedByName, long cashedTime, boolean cancelled) {
        this.checkId = checkId;
        this.issuerId = issuerId;
        this.issuerName = issuerName;
        this.amount = amount;
        this.memo = memo;
        this.createdTime = createdTime;
        this.cashed = cashed;
        this.cashedById = cashedById;
        this.cashedByName = cashedByName;
        this.cashedTime = cashedTime;
        this.cancelled = cancelled;
    }

    public UUID getCheckId() {
        return this.checkId;
    }

    public String getCheckCode() {
        return this.checkId.toString().substring(0, 8).toUpperCase();
    }

    public UUID getIssuerId() {
        return this.issuerId;
    }

    public String getIssuerName() {
        return this.issuerName;
    }

    public double getAmount() {
        return this.amount;
    }

    public String getMemo() {
        return this.memo;
    }

    public long getCreatedTime() {
        return this.createdTime;
    }

    public boolean isCashed() {
        return this.cashed;
    }

    public void setCashed(boolean cashed) {
        this.cashed = cashed;
    }

    public UUID getCashedById() {
        return this.cashedById;
    }

    public void setCashedById(UUID cashedById) {
        this.cashedById = cashedById;
    }

    public String getCashedByName() {
        return this.cashedByName;
    }

    public void setCashedByName(String cashedByName) {
        this.cashedByName = cashedByName;
    }

    public long getCashedTime() {
        return this.cashedTime;
    }

    public void setCashedTime(long cashedTime) {
        this.cashedTime = cashedTime;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean isValid() {
        return !this.cashed && !this.cancelled;
    }

    public void cash(UUID cashedById, String cashedByName) {
        this.cashed = true;
        this.cashedById = cashedById;
        this.cashedByName = cashedByName;
        this.cashedTime = System.currentTimeMillis();
    }

    public void cancel() {
        this.cancelled = true;
    }

    public long getAgeInMillis() {
        return System.currentTimeMillis() - this.createdTime;
    }

    public long getAgeInHours() {
        return this.getAgeInMillis() / 3600000L;
    }

    public long getAgeInDays() {
        return this.getAgeInHours() / 24L;
    }

    public boolean isExpired(long expirationDays) {
        return this.getAgeInDays() > expirationDays;
    }

    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("checkId", (Object)this.checkId.toString());
        json.put("issuerId", (Object)this.issuerId.toString());
        json.put("issuerName", (Object)this.issuerName);
        json.put("amount", this.amount);
        json.put("memo", (Object)(this.memo != null ? this.memo : ""));
        json.put("createdTime", this.createdTime);
        json.put("cashed", this.cashed);
        json.put("cashedById", (Object)(this.cashedById != null ? this.cashedById.toString() : ""));
        json.put("cashedByName", (Object)(this.cashedByName != null ? this.cashedByName : ""));
        json.put("cashedTime", this.cashedTime);
        json.put("cancelled", this.cancelled);
        return json;
    }

    public static Check fromJSON(JSONObject json) {
        UUID checkId = UUID.fromString(json.getString("checkId"));
        UUID issuerId = UUID.fromString(json.getString("issuerId"));
        String issuerName = json.getString("issuerName");
        double amount = json.getDouble("amount");
        String memo = json.optString("memo", "");
        long createdTime = json.getLong("createdTime");
        boolean cashed = json.getBoolean("cashed");
        String cashedByIdStr = json.optString("cashedById", "");
        UUID cashedById = cashedByIdStr.isEmpty() ? null : UUID.fromString(cashedByIdStr);
        String cashedByName = json.optString("cashedByName", "");
        if (cashedByName.isEmpty()) {
            cashedByName = null;
        }
        long cashedTime = json.optLong("cashedTime", 0L);
        boolean cancelled = json.optBoolean("cancelled", false);
        return new Check(checkId, issuerId, issuerName, amount, memo, createdTime, cashed, cashedById, cashedByName, cashedTime, cancelled);
    }

    public String toString() {
        return String.format("Check{code=%s, issuer=%s, amount=%.2f, valid=%s}", this.getCheckCode(), this.issuerName, this.amount, this.isValid());
    }
}
