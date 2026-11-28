/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.data;

import java.util.UUID;
import org.json.JSONObject;

public class PlayerAccount {
    private final UUID playerId;
    private final String playerName;
    private double balance;
    private long lastSeen;
    private double bankBalance;
    private long lastDailyReward;
    private int loginStreak;
    private double loanAmount;
    private double loanDebt;
    private long loanTakenTime;
    private int achievementsUnlocked;

    public PlayerAccount(UUID playerId, String playerName) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.balance = 0.0;
        this.lastSeen = System.currentTimeMillis();
        this.bankBalance = 0.0;
        this.lastDailyReward = 0L;
        this.loginStreak = 0;
        this.loanAmount = 0.0;
        this.loanDebt = 0.0;
        this.loanTakenTime = 0L;
        this.achievementsUnlocked = 0;
    }

    public PlayerAccount(UUID playerId, String playerName, double balance) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.balance = balance;
        this.lastSeen = System.currentTimeMillis();
        this.bankBalance = 0.0;
        this.lastDailyReward = 0L;
        this.loginStreak = 0;
        this.loanAmount = 0.0;
        this.loanDebt = 0.0;
        this.loanTakenTime = 0L;
        this.achievementsUnlocked = 0;
    }

    public UUID getPlayerId() {
        return this.playerId;
    }

    public String getPlayerName() {
        return this.playerName;
    }

    public double getBalance() {
        return this.balance;
    }

    public long getLastSeen() {
        return this.lastSeen;
    }

    public void setBalance(double balance) {
        this.balance = Math.max(0.0, balance);
        this.updateLastSeen();
    }

    public void updateLastSeen() {
        this.lastSeen = System.currentTimeMillis();
    }

    public boolean addBalance(double amount) {
        if (amount < 0.0) {
            return false;
        }
        this.balance += amount;
        this.updateLastSeen();
        return true;
    }

    public boolean removeBalance(double amount) {
        if (!(amount < 0.0) && !(amount > this.balance)) {
            this.balance -= amount;
            this.updateLastSeen();
            return true;
        }
        return false;
    }

    public boolean hasBalance(double amount) {
        return this.balance >= amount;
    }

    public double getBankBalance() {
        return this.bankBalance;
    }

    public void setBankBalance(double bankBalance) {
        this.bankBalance = Math.max(0.0, bankBalance);
    }

    public boolean depositToBank(double amount) {
        if (!(amount <= 0.0) && this.hasBalance(amount)) {
            this.balance -= amount;
            this.bankBalance += amount;
            this.updateLastSeen();
            return true;
        }
        return false;
    }

    public boolean withdrawFromBank(double amount) {
        if (!(amount <= 0.0) && !(amount > this.bankBalance)) {
            this.bankBalance -= amount;
            this.balance += amount;
            this.updateLastSeen();
            return true;
        }
        return false;
    }

    public double getTotalWealth() {
        return this.balance + this.bankBalance;
    }

    public long getLastDailyReward() {
        return this.lastDailyReward;
    }

    public void setLastDailyReward(long lastDailyReward) {
        this.lastDailyReward = lastDailyReward;
    }

    public int getLoginStreak() {
        return this.loginStreak;
    }

    public void setLoginStreak(int loginStreak) {
        this.loginStreak = loginStreak;
    }

    public void incrementLoginStreak() {
        ++this.loginStreak;
    }

    public void resetLoginStreak() {
        this.loginStreak = 0;
    }

    public double getLoanAmount() {
        return this.loanAmount;
    }

    public void setLoanAmount(double loanAmount) {
        this.loanAmount = loanAmount;
    }

    public double getLoanDebt() {
        return this.loanDebt;
    }

    public void setLoanDebt(double loanDebt) {
        this.loanDebt = Math.max(0.0, loanDebt);
    }

    public long getLoanTakenTime() {
        return this.loanTakenTime;
    }

    public void setLoanTakenTime(long loanTakenTime) {
        this.loanTakenTime = loanTakenTime;
    }

    public boolean hasActiveLoan() {
        return this.loanDebt > 0.0;
    }

    public boolean payLoan(double amount) {
        if (!(amount <= 0.0) && this.hasBalance(amount)) {
            double payAmount = Math.min(amount, this.loanDebt);
            this.balance -= payAmount;
            this.loanDebt -= payAmount;
            if (this.loanDebt <= 0.0) {
                this.loanAmount = 0.0;
                this.loanTakenTime = 0L;
            }
            this.updateLastSeen();
            return true;
        }
        return false;
    }

    public int getAchievementsUnlocked() {
        return this.achievementsUnlocked;
    }

    public void setAchievementsUnlocked(int achievementsUnlocked) {
        this.achievementsUnlocked = achievementsUnlocked;
    }

    public void incrementAchievements() {
        ++this.achievementsUnlocked;
    }

    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("playerId", (Object)this.playerId.toString());
        json.put("playerName", (Object)this.playerName);
        json.put("balance", this.balance);
        json.put("lastSeen", this.lastSeen);
        json.put("bankBalance", this.bankBalance);
        json.put("lastDailyReward", this.lastDailyReward);
        json.put("loginStreak", this.loginStreak);
        json.put("loanAmount", this.loanAmount);
        json.put("loanDebt", this.loanDebt);
        json.put("loanTakenTime", this.loanTakenTime);
        json.put("achievementsUnlocked", this.achievementsUnlocked);
        return json;
    }

    public static PlayerAccount fromJSON(JSONObject json) {
        UUID playerId = UUID.fromString(json.getString("playerId"));
        String playerName = json.getString("playerName");
        double balance = json.getDouble("balance");
        PlayerAccount account = new PlayerAccount(playerId, playerName, balance);
        if (json.has("lastSeen")) {
            account.lastSeen = json.getLong("lastSeen");
        }
        if (json.has("bankBalance")) {
            account.bankBalance = json.getDouble("bankBalance");
        }
        if (json.has("lastDailyReward")) {
            account.lastDailyReward = json.getLong("lastDailyReward");
        }
        if (json.has("loginStreak")) {
            account.loginStreak = json.getInt("loginStreak");
        }
        if (json.has("loanAmount")) {
            account.loanAmount = json.getDouble("loanAmount");
        }
        if (json.has("loanDebt")) {
            account.loanDebt = json.getDouble("loanDebt");
        }
        if (json.has("loanTakenTime")) {
            account.loanTakenTime = json.getLong("loanTakenTime");
        }
        if (json.has("achievementsUnlocked")) {
            account.achievementsUnlocked = json.getInt("achievementsUnlocked");
        }
        return account;
    }

    public String toString() {
        return String.format("PlayerAccount{name='%s', balance=%.2f, bank=%.2f}", this.playerName, this.balance, this.bankBalance);
    }
}
