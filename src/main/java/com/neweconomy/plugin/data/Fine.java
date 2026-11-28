/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.data;

import java.util.UUID;
import org.json.JSONObject;

public class Fine {
    private final UUID fineId;
    private final UUID targetId;
    private final String targetName;
    private final UUID issuerId;
    private final String issuerName;
    private final double amount;
    private final String reason;
    private final long issuedTime;
    private boolean paid;
    private long paidTime;
    private boolean pardoned;
    private UUID pardonedById;
    private String pardonedByName;
    private long pardonedTime;

    public Fine(UUID targetId, String targetName, UUID issuerId, String issuerName, double amount, String reason) {
        this.fineId = UUID.randomUUID();
        this.targetId = targetId;
        this.targetName = targetName;
        this.issuerId = issuerId;
        this.issuerName = issuerName;
        this.amount = amount;
        this.reason = reason;
        this.issuedTime = System.currentTimeMillis();
        this.paid = false;
        this.paidTime = 0L;
        this.pardoned = false;
        this.pardonedById = null;
        this.pardonedByName = null;
        this.pardonedTime = 0L;
    }

    public Fine(UUID fineId, UUID targetId, String targetName, UUID issuerId, String issuerName, double amount, String reason, long issuedTime, boolean paid, long paidTime, boolean pardoned, UUID pardonedById, String pardonedByName, long pardonedTime) {
        this.fineId = fineId;
        this.targetId = targetId;
        this.targetName = targetName;
        this.issuerId = issuerId;
        this.issuerName = issuerName;
        this.amount = amount;
        this.reason = reason;
        this.issuedTime = issuedTime;
        this.paid = paid;
        this.paidTime = paidTime;
        this.pardoned = pardoned;
        this.pardonedById = pardonedById;
        this.pardonedByName = pardonedByName;
        this.pardonedTime = pardonedTime;
    }

    public UUID getFineId() {
        return this.fineId;
    }

    public String getFineCode() {
        return this.fineId.toString().substring(0, 8).toUpperCase();
    }

    public UUID getTargetId() {
        return this.targetId;
    }

    public String getTargetName() {
        return this.targetName;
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

    public String getReason() {
        return this.reason;
    }

    public long getIssuedTime() {
        return this.issuedTime;
    }

    public boolean isPaid() {
        return this.paid;
    }

    public void setPaid(boolean paid) {
        this.paid = paid;
    }

    public long getPaidTime() {
        return this.paidTime;
    }

    public void setPaidTime(long paidTime) {
        this.paidTime = paidTime;
    }

    public boolean isPardoned() {
        return this.pardoned;
    }

    public void setPardoned(boolean pardoned) {
        this.pardoned = pardoned;
    }

    public UUID getPardonedById() {
        return this.pardonedById;
    }

    public void setPardonedById(UUID pardonedById) {
        this.pardonedById = pardonedById;
    }

    public String getPardonedByName() {
        return this.pardonedByName;
    }

    public void setPardonedByName(String pardonedByName) {
        this.pardonedByName = pardonedByName;
    }

    public long getPardonedTime() {
        return this.pardonedTime;
    }

    public void setPardonedTime(long pardonedTime) {
        this.pardonedTime = pardonedTime;
    }

    public boolean isActive() {
        return !this.paid && !this.pardoned;
    }

    public boolean isResolved() {
        return this.paid || this.pardoned;
    }

    public void pay() {
        this.paid = true;
        this.paidTime = System.currentTimeMillis();
    }

    public void pardon(UUID pardonedById, String pardonedByName) {
        this.pardoned = true;
        this.pardonedById = pardonedById;
        this.pardonedByName = pardonedByName;
        this.pardonedTime = System.currentTimeMillis();
    }

    public long getAgeInMillis() {
        return System.currentTimeMillis() - this.issuedTime;
    }

    public long getAgeInHours() {
        return this.getAgeInMillis() / 3600000L;
    }

    public long getAgeInDays() {
        return this.getAgeInHours() / 24L;
    }

    public String getStatusString() {
        if (this.paid) {
            return "Paid";
        }
        if (this.pardoned) {
            return "Pardoned";
        }
        return "Pending";
    }

    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("fineId", (Object)this.fineId.toString());
        json.put("targetId", (Object)this.targetId.toString());
        json.put("targetName", (Object)this.targetName);
        json.put("issuerId", (Object)(this.issuerId != null ? this.issuerId.toString() : "CONSOLE"));
        json.put("issuerName", (Object)(this.issuerName != null ? this.issuerName : "Console"));
        json.put("amount", this.amount);
        json.put("reason", (Object)(this.reason != null ? this.reason : ""));
        json.put("issuedTime", this.issuedTime);
        json.put("paid", this.paid);
        json.put("paidTime", this.paidTime);
        json.put("pardoned", this.pardoned);
        json.put("pardonedById", (Object)(this.pardonedById != null ? this.pardonedById.toString() : ""));
        json.put("pardonedByName", (Object)(this.pardonedByName != null ? this.pardonedByName : ""));
        json.put("pardonedTime", this.pardonedTime);
        return json;
    }

    public static Fine fromJSON(JSONObject json) {
        UUID fineId = UUID.fromString(json.getString("fineId"));
        UUID targetId = UUID.fromString(json.getString("targetId"));
        String targetName = json.getString("targetName");
        String issuerIdStr = json.optString("issuerId", "CONSOLE");
        UUID issuerId = issuerIdStr.equals("CONSOLE") ? null : UUID.fromString(issuerIdStr);
        String issuerName = json.optString("issuerName", "Console");
        double amount = json.getDouble("amount");
        String reason = json.optString("reason", "");
        long issuedTime = json.getLong("issuedTime");
        boolean paid = json.getBoolean("paid");
        long paidTime = json.optLong("paidTime", 0L);
        boolean pardoned = json.optBoolean("pardoned", false);
        String pardonedByIdStr = json.optString("pardonedById", "");
        UUID pardonedById = pardonedByIdStr.isEmpty() ? null : UUID.fromString(pardonedByIdStr);
        String pardonedByName = json.optString("pardonedByName", "");
        if (pardonedByName.isEmpty()) {
            pardonedByName = null;
        }
        long pardonedTime = json.optLong("pardonedTime", 0L);
        return new Fine(fineId, targetId, targetName, issuerId, issuerName, amount, reason, issuedTime, paid, paidTime, pardoned, pardonedById, pardonedByName, pardonedTime);
    }

    public String toString() {
        return String.format("Fine{code=%s, target=%s, amount=%.2f, status=%s, reason=%s}", this.getFineCode(), this.targetName, this.amount, this.getStatusString(), this.reason);
    }
}
