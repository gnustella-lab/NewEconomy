/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.data;

import java.util.UUID;

public class PaymentRequest {
    private final UUID requesterId;
    private final UUID targetId;
    private final double amount;
    private final String reason;
    private final long timestamp;
    private boolean accepted;
    private boolean cancelled;

    public PaymentRequest(UUID requesterId, UUID targetId, double amount, String reason) {
        this.requesterId = requesterId;
        this.targetId = targetId;
        this.amount = amount;
        this.reason = reason;
        this.timestamp = System.currentTimeMillis();
        this.accepted = false;
        this.cancelled = false;
    }

    public UUID getRequesterId() {
        return this.requesterId;
    }

    public UUID getTargetId() {
        return this.targetId;
    }

    public double getAmount() {
        return this.amount;
    }

    public String getReason() {
        return this.reason;
    }

    public long getTimestamp() {
        return this.timestamp;
    }

    public boolean isAccepted() {
        return this.accepted;
    }

    public void setAccepted(boolean accepted) {
        this.accepted = accepted;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() - this.timestamp > 300000L;
    }

    public boolean isActive() {
        return !this.accepted && !this.cancelled && !this.isExpired();
    }
}
