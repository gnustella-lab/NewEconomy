/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.data;

import java.util.UUID;
import org.json.JSONObject;

public class CoinflipGame {
    private final UUID gameId;
    private final UUID creatorId;
    private final String creatorName;
    private final double betAmount;
    private final CoinSide creatorChoice;
    private final long createdTime;
    private GameStatus status;
    private UUID opponentId;
    private String opponentName;
    private CoinSide result;
    private UUID winnerId;
    private String winnerName;
    private long finishedTime;

    public CoinflipGame(UUID creatorId, String creatorName, double betAmount, CoinSide creatorChoice) {
        this.gameId = UUID.randomUUID();
        this.creatorId = creatorId;
        this.creatorName = creatorName;
        this.betAmount = betAmount;
        this.creatorChoice = creatorChoice;
        this.createdTime = System.currentTimeMillis();
        this.status = GameStatus.WAITING;
        this.opponentId = null;
        this.opponentName = null;
        this.result = null;
        this.winnerId = null;
        this.winnerName = null;
        this.finishedTime = 0L;
    }

    public CoinflipGame(UUID gameId, UUID creatorId, String creatorName, double betAmount, CoinSide creatorChoice, long createdTime, GameStatus status, UUID opponentId, String opponentName, CoinSide result, UUID winnerId, String winnerName, long finishedTime) {
        this.gameId = gameId;
        this.creatorId = creatorId;
        this.creatorName = creatorName;
        this.betAmount = betAmount;
        this.creatorChoice = creatorChoice;
        this.createdTime = createdTime;
        this.status = status;
        this.opponentId = opponentId;
        this.opponentName = opponentName;
        this.result = result;
        this.winnerId = winnerId;
        this.winnerName = winnerName;
        this.finishedTime = finishedTime;
    }

    public UUID getGameId() {
        return this.gameId;
    }

    public String getGameCode() {
        return this.gameId.toString().substring(0, 8).toUpperCase();
    }

    public UUID getCreatorId() {
        return this.creatorId;
    }

    public String getCreatorName() {
        return this.creatorName;
    }

    public double getBetAmount() {
        return this.betAmount;
    }

    public double getPrizePool() {
        return this.betAmount * 2.0;
    }

    public CoinSide getCreatorChoice() {
        return this.creatorChoice;
    }

    public CoinSide getOpponentChoice() {
        return this.creatorChoice.opposite();
    }

    public long getCreatedTime() {
        return this.createdTime;
    }

    public GameStatus getStatus() {
        return this.status;
    }

    public void setStatus(GameStatus status) {
        this.status = status;
    }

    public UUID getOpponentId() {
        return this.opponentId;
    }

    public void setOpponentId(UUID opponentId) {
        this.opponentId = opponentId;
    }

    public String getOpponentName() {
        return this.opponentName;
    }

    public void setOpponentName(String opponentName) {
        this.opponentName = opponentName;
    }

    public CoinSide getResult() {
        return this.result;
    }

    public void setResult(CoinSide result) {
        this.result = result;
    }

    public UUID getWinnerId() {
        return this.winnerId;
    }

    public void setWinnerId(UUID winnerId) {
        this.winnerId = winnerId;
    }

    public String getWinnerName() {
        return this.winnerName;
    }

    public void setWinnerName(String winnerName) {
        this.winnerName = winnerName;
    }

    public long getFinishedTime() {
        return this.finishedTime;
    }

    public void setFinishedTime(long finishedTime) {
        this.finishedTime = finishedTime;
    }

    public boolean isWaiting() {
        return this.status == GameStatus.WAITING;
    }

    public boolean isCompleted() {
        return this.status == GameStatus.COMPLETED;
    }

    public boolean isCancelled() {
        return this.status == GameStatus.CANCELLED;
    }

    public boolean isExpired() {
        return this.status == GameStatus.EXPIRED;
    }

    public boolean canJoin() {
        return this.status == GameStatus.WAITING;
    }

    public void join(UUID opponentId, String opponentName) {
        this.opponentId = opponentId;
        this.opponentName = opponentName;
        this.status = GameStatus.IN_PROGRESS;
    }

    public void flip() {
        if (this.status != GameStatus.IN_PROGRESS) {
            throw new IllegalStateException("Cannot flip coin: game is not in progress");
        }
        this.result = CoinSide.random();
        this.finishedTime = System.currentTimeMillis();
        if (this.result == this.creatorChoice) {
            this.winnerId = this.creatorId;
            this.winnerName = this.creatorName;
        } else {
            this.winnerId = this.opponentId;
            this.winnerName = this.opponentName;
        }
        this.status = GameStatus.COMPLETED;
    }

    public void cancel() {
        this.status = GameStatus.CANCELLED;
    }

    public void expire() {
        this.status = GameStatus.EXPIRED;
    }

    public long getAgeInMillis() {
        return System.currentTimeMillis() - this.createdTime;
    }

    public long getAgeInMinutes() {
        return this.getAgeInMillis() / 60000L;
    }

    public long getAgeInHours() {
        return this.getAgeInMinutes() / 60L;
    }

    public boolean shouldExpire(long expirationMinutes) {
        return this.status == GameStatus.WAITING && this.getAgeInMinutes() > expirationMinutes;
    }

    public boolean isCreator(UUID playerId) {
        return this.creatorId.equals(playerId);
    }

    public boolean isOpponent(UUID playerId) {
        return this.opponentId != null && this.opponentId.equals(playerId);
    }

    public boolean isParticipant(UUID playerId) {
        return this.isCreator(playerId) || this.isOpponent(playerId);
    }

    public boolean isWinner(UUID playerId) {
        return this.winnerId != null && this.winnerId.equals(playerId);
    }

    public boolean isLoser(UUID playerId) {
        return this.isCompleted() && this.isParticipant(playerId) && !this.isWinner(playerId);
    }

    public UUID getLoserId() {
        if (!this.isCompleted() || this.winnerId == null) {
            return null;
        }
        return this.winnerId.equals(this.creatorId) ? this.opponentId : this.creatorId;
    }

    public String getLoserName() {
        if (!this.isCompleted() || this.winnerId == null) {
            return null;
        }
        return this.winnerId.equals(this.creatorId) ? this.opponentName : this.creatorName;
    }

    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("gameId", (Object)this.gameId.toString());
        json.put("creatorId", (Object)this.creatorId.toString());
        json.put("creatorName", (Object)this.creatorName);
        json.put("betAmount", this.betAmount);
        json.put("creatorChoice", (Object)this.creatorChoice.name());
        json.put("createdTime", this.createdTime);
        json.put("status", (Object)this.status.name());
        json.put("opponentId", (Object)(this.opponentId != null ? this.opponentId.toString() : ""));
        json.put("opponentName", (Object)(this.opponentName != null ? this.opponentName : ""));
        json.put("result", (Object)(this.result != null ? this.result.name() : ""));
        json.put("winnerId", (Object)(this.winnerId != null ? this.winnerId.toString() : ""));
        json.put("winnerName", (Object)(this.winnerName != null ? this.winnerName : ""));
        json.put("finishedTime", this.finishedTime);
        return json;
    }

    public static CoinflipGame fromJSON(JSONObject json) {
        String resultStr;
        UUID gameId = UUID.fromString(json.getString("gameId"));
        UUID creatorId = UUID.fromString(json.getString("creatorId"));
        String creatorName = json.getString("creatorName");
        double betAmount = json.getDouble("betAmount");
        CoinSide creatorChoice = CoinSide.valueOf(json.getString("creatorChoice"));
        long createdTime = json.getLong("createdTime");
        GameStatus status = GameStatus.valueOf(json.getString("status"));
        String opponentIdStr = json.optString("opponentId", "");
        UUID opponentId = opponentIdStr.isEmpty() ? null : UUID.fromString(opponentIdStr);
        String opponentName = json.optString("opponentName", "");
        if (opponentName.isEmpty()) {
            opponentName = null;
        }
        CoinSide result = (resultStr = json.optString("result", "")).isEmpty() ? null : CoinSide.valueOf(resultStr);
        String winnerIdStr = json.optString("winnerId", "");
        UUID winnerId = winnerIdStr.isEmpty() ? null : UUID.fromString(winnerIdStr);
        String winnerName = json.optString("winnerName", "");
        if (winnerName.isEmpty()) {
            winnerName = null;
        }
        long finishedTime = json.optLong("finishedTime", 0L);
        return new CoinflipGame(gameId, creatorId, creatorName, betAmount, creatorChoice, createdTime, status, opponentId, opponentName, result, winnerId, winnerName, finishedTime);
    }

    public String toString() {
        return String.format("CoinflipGame{code=%s, creator=%s, bet=%.2f, status=%s, winner=%s}", this.getGameCode(), this.creatorName, this.betAmount, this.status.getDisplayName(), this.winnerName != null ? this.winnerName : "N/A");
    }

    public static enum CoinSide {
        HEADS("Heads"),
        TAILS("Tails");

        private final String displayName;

        private CoinSide(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return this.displayName;
        }

        public CoinSide opposite() {
            return this == HEADS ? TAILS : HEADS;
        }

        public static CoinSide random() {
            return Math.random() < 0.5 ? HEADS : TAILS;
        }
    }

    public static enum GameStatus {
        WAITING("Waiting"),
        IN_PROGRESS("In Progress"),
        COMPLETED("Completed"),
        CANCELLED("Cancelled"),
        EXPIRED("Expired");

        private final String displayName;

        private GameStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return this.displayName;
        }
    }
}
