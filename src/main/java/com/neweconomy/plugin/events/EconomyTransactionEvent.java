/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.events;

import org.bukkit.OfflinePlayer;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class EconomyTransactionEvent
extends Event
implements Cancellable {
    private static final HandlerList handlers = new HandlerList();
    private boolean cancelled = false;
    private final OfflinePlayer from;
    private final OfflinePlayer to;
    private final double amount;
    private final TransactionType type;

    public EconomyTransactionEvent(OfflinePlayer from, OfflinePlayer to, double amount, TransactionType type) {
        this.from = from;
        this.to = to;
        this.amount = amount;
        this.type = type;
    }

    public OfflinePlayer getFrom() {
        return this.from;
    }

    public OfflinePlayer getTo() {
        return this.to;
    }

    public double getAmount() {
        return this.amount;
    }

    public TransactionType getType() {
        return this.type;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    public enum TransactionType {
        PLAYER_TRANSFER,
        ADMIN_GIVE,
        ADMIN_TAKE,
        ADMIN_SET
    }
}
