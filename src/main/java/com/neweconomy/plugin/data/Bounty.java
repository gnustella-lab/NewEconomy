/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.data;

import java.util.UUID;
import org.json.JSONObject;

public class Bounty {
    private final UUID bountyId;
    private final UUID placerId;
    private final String placerName;
    private final UUID targetId;
    private final String targetName;
    private double amount;
    private final long createdTime;
    private boolean claimed;
    private UUID claimerId;
    private String claimerName;
    private long claimedTime;
    private String reason;

    public Bounty(UUID placerId, String placerName, UUID targetId, String targetName, double amount, String reason) {
        this.bountyId = UUID.randomUUID();
        this.placerId = placerId;
        this.placerName = placerName;
        this.targetId = targetId;
        this.targetName = targetName;
        this.amount = amount;
        this.reason = reason;
        this.createdTime = System.currentTimeMillis();
        this.claimed = false;
        this.claimerId = null;
        this.claimerName = null;
        this.claimedTime = 0L;
    }

    public Bounty(UUID bountyId, UUID placerId, String placerName, UUID targetId, String targetName, double amount, String reason, long createdTime, boolean claimed, UUID claimerId, String claimerName, long claimedTime) {
        this.bountyId = bountyId;
        this.placerId = placerId;
        this.placerName = placerName;
        this.targetId = targetId;
        this.targetName = targetName;
        this.amount = amount;
        this.reason = reason;
        this.createdTime = createdTime;
        this.claimed = claimed;
        this.claimerId = claimerId;
        this.claimerName = claimerName;
        this.claimedTime = claimedTime;
    }

    public UUID getBountyId() {
        return this.bountyId;
    }

    public UUID getPlacerId() {
        return this.placerId;
    }

    public String getPlacerName() {
        return this.placerName;
    }

    public UUID getTargetId() {
        return this.targetId;
    }

    public String getTargetName() {
        return this.targetName;
    }

    public double getAmount() {
        return this.amount;
    }

    public void addAmount(double additionalAmount) {
        this.amount += additionalAmount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getReason() {
        return this.reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public long getCreatedTime() {
        return this.createdTime;
    }

    public boolean isClaimed() {
        return this.claimed;
    }

    public void setClaimed(boolean claimed) {
        this.claimed = claimed;
    }

    public UUID getClaimerId() {
        return this.claimerId;
    }

    public void setClaimerId(UUID claimerId) {
        this.claimerId = claimerId;
    }

    public String getClaimerName() {
        return this.claimerName;
    }

    public void setClaimerName(String claimerName) {
        this.claimerName = claimerName;
    }

    public long getClaimedTime() {
        return this.claimedTime;
    }

    public void setClaimedTime(long claimedTime) {
        this.claimedTime = claimedTime;
    }

    public boolean isActive() {
        return !this.claimed;
    }

    public void claim(UUID claimerId, String claimerName) {
        this.claimed = true;
        this.claimerId = claimerId;
        this.claimerName = claimerName;
        this.claimedTime = System.currentTimeMillis();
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

    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("bountyId", (Object)this.bountyId.toString());
        json.put("placerId", (Object)this.placerId.toString());
        json.put("placerName", (Object)this.placerName);
        json.put("targetId", (Object)this.targetId.toString());
        json.put("targetName", (Object)this.targetName);
        json.put("amount", this.amount);
        json.put("reason", (Object)(this.reason != null ? this.reason : ""));
        json.put("createdTime", this.createdTime);
        json.put("claimed", this.claimed);
        json.put("claimerId", (Object)(this.claimerId != null ? this.claimerId.toString() : ""));
        json.put("claimerName", (Object)(this.claimerName != null ? this.claimerName : ""));
        json.put("claimedTime", this.claimedTime);
        return json;
    }

    public static Bounty fromJSON(JSONObject json) {
        UUID bountyId = UUID.fromString(json.getString("bountyId"));
        UUID placerId = UUID.fromString(json.getString("placerId"));
        String placerName = json.getString("placerName");
        UUID targetId = UUID.fromString(json.getString("targetId"));
        String targetName = json.getString("targetName");
        double amount = json.getDouble("amount");
        String reason = json.optString("reason", "");
        long createdTime = json.getLong("createdTime");
        boolean claimed = json.getBoolean("claimed");
        String claimerIdStr = json.optString("claimerId", "");
        UUID claimerId = claimerIdStr.isEmpty() ? null : UUID.fromString(claimerIdStr);
        String claimerName = json.optString("claimerName", "");
        if (claimerName.isEmpty()) {
            claimerName = null;
        }
        long claimedTime = json.optLong("claimedTime", 0L);
        return new Bounty(bountyId, placerId, placerName, targetId, targetName, amount, reason, createdTime, claimed, claimerId, claimerName, claimedTime);
    }

    public String toString() {
        return String.format("Bounty{id=%s, target=%s, amount=%.2f, claimed=%s}", this.bountyId.toString().substring(0, 8), this.targetName, this.amount, this.claimed);
    }
}
