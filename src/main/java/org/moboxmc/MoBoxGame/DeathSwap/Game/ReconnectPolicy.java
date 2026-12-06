package org.moboxmc.MoBoxGame.DeathSwap.Game;

/**
 * 重连窗口和比赛短 ID 校验规则。
 */
public final class ReconnectPolicy {
    private ReconnectPolicy() {
    }

    public static boolean isWithinGrace(long disconnectedAt,long now,int graceSeconds) {
        if (disconnectedAt <= 0L) {
            return false;
        }
        long elapsed = Math.max(0L,now - disconnectedAt);
        long graceMillis = Math.max(0L,graceSeconds) * 1000L;
        return elapsed <= graceMillis;
    }

    public static boolean matchIdsEqual(String currentMatchId,String disconnectedMatchId) {
        return currentMatchId != null && disconnectedMatchId != null
                && currentMatchId.equals(disconnectedMatchId);
    }

    public static boolean canRestore(boolean requireMatchId,String currentMatchId,String disconnectedMatchId,
                                     long disconnectedAt,long now,int graceSeconds) {
        if (!isWithinGrace(disconnectedAt,now,graceSeconds)) {
            return false;
        }
        return !requireMatchId || matchIdsEqual(currentMatchId,disconnectedMatchId);
    }
}