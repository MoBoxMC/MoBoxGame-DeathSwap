package org.moboxmc.MoBoxGame.DeathSwap.game;

/**
 * 一局比赛的结算结果。
 */
public final class MatchOutcome {
    private final String matchId;
    private final String result;
    private final String winnerName;
    private final long startedAt;
    private final long endedAt;

    public MatchOutcome(String matchId,String result,String winnerName,long startedAt,long endedAt) {
        this.matchId = matchId;
        this.result = result;
        this.winnerName = winnerName;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
    }

    public String getMatchId() {
        return matchId;
    }

    public String getResult() {
        return result;
    }

    public String getWinnerName() {
        return winnerName;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public long getEndedAt() {
        return endedAt;
    }
}