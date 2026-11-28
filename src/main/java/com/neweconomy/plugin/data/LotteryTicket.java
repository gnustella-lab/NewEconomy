/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.data;

import java.util.UUID;
import org.json.JSONObject;

public class LotteryTicket {
    private final UUID ticketId;
    private final UUID playerId;
    private final String playerName;
    private final int[] numbers;
    private final double ticketPrice;
    private final long purchaseTime;
    private final int lotteryRound;

    public LotteryTicket(UUID playerId, String playerName, int[] numbers, double ticketPrice, int lotteryRound) {
        this.ticketId = UUID.randomUUID();
        this.playerId = playerId;
        this.playerName = playerName;
        this.numbers = numbers;
        this.ticketPrice = ticketPrice;
        this.purchaseTime = System.currentTimeMillis();
        this.lotteryRound = lotteryRound;
    }

    public LotteryTicket(UUID ticketId, UUID playerId, String playerName, int[] numbers, double ticketPrice, long purchaseTime, int lotteryRound) {
        this.ticketId = ticketId;
        this.playerId = playerId;
        this.playerName = playerName;
        this.numbers = numbers;
        this.ticketPrice = ticketPrice;
        this.purchaseTime = purchaseTime;
        this.lotteryRound = lotteryRound;
    }

    public UUID getTicketId() {
        return this.ticketId;
    }

    public UUID getPlayerId() {
        return this.playerId;
    }

    public String getPlayerName() {
        return this.playerName;
    }

    public int[] getNumbers() {
        return this.numbers;
    }

    public double getTicketPrice() {
        return this.ticketPrice;
    }

    public long getPurchaseTime() {
        return this.purchaseTime;
    }

    public int getLotteryRound() {
        return this.lotteryRound;
    }

    public int countMatchingNumbers(int[] winningNumbers) {
        int matches = 0;
        block0: for (int playerNum : this.numbers) {
            for (int winningNum : winningNumbers) {
                if (playerNum != winningNum) continue;
                ++matches;
                continue block0;
            }
        }
        return matches;
    }

    public boolean hasAllNumbers(int[] winningNumbers) {
        return this.countMatchingNumbers(winningNumbers) == winningNumbers.length;
    }

    public String getNumbersAsString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < this.numbers.length; ++i) {
            sb.append(this.numbers[i]);
            if (i >= this.numbers.length - 1) continue;
            sb.append(", ");
        }
        return sb.toString();
    }

    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("ticketId", (Object)this.ticketId.toString());
        json.put("playerId", (Object)this.playerId.toString());
        json.put("playerName", (Object)this.playerName);
        StringBuilder numbersStr = new StringBuilder();
        for (int i = 0; i < this.numbers.length; ++i) {
            numbersStr.append(this.numbers[i]);
            if (i >= this.numbers.length - 1) continue;
            numbersStr.append(",");
        }
        json.put("numbers", (Object)numbersStr.toString());
        json.put("ticketPrice", this.ticketPrice);
        json.put("purchaseTime", this.purchaseTime);
        json.put("lotteryRound", this.lotteryRound);
        return json;
    }

    public static LotteryTicket fromJSON(JSONObject json) {
        UUID ticketId = UUID.fromString(json.getString("ticketId"));
        UUID playerId = UUID.fromString(json.getString("playerId"));
        String playerName = json.getString("playerName");
        String[] numbersStrArray = json.getString("numbers").split(",");
        int[] numbers = new int[numbersStrArray.length];
        for (int i = 0; i < numbersStrArray.length; ++i) {
            numbers[i] = Integer.parseInt(numbersStrArray[i].trim());
        }
        double ticketPrice = json.getDouble("ticketPrice");
        long purchaseTime = json.getLong("purchaseTime");
        int lotteryRound = json.getInt("lotteryRound");
        return new LotteryTicket(ticketId, playerId, playerName, numbers, ticketPrice, purchaseTime, lotteryRound);
    }

    public String toString() {
        return String.format("LotteryTicket{id=%s, player=%s, numbers=%s, round=%d}", this.ticketId.toString().substring(0, 8), this.playerName, this.getNumbersAsString(), this.lotteryRound);
    }
}
