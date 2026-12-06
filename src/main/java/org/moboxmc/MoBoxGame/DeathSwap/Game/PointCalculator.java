package org.moboxmc.MoBoxGame.DeathSwap.Game;

/**
 * 比赛积分基础计算与倍率舍入。
 */
public final class PointCalculator {
    private PointCalculator() {
    }

    public static long base(long participation,long perKill,long winner,long kills,boolean isWinner) {
        long safeParticipation = Math.max(0L,participation);
        long safePerKill = Math.max(0L,perKill);
        long safeWinner = Math.max(0L,winner);
        long safeKills = Math.max(0L,kills);
        long total = safeParticipation + safePerKill * safeKills;
        if (isWinner) {
            total += safeWinner;
        }
        return Math.max(0L,total);
    }

    public static long applyMultiplier(long points,double multiplier) {
        if (points <= 0L) {
            return 0L;
        }
        double safeMultiplier = multiplier <= 0.0D ? 1.0D : multiplier;
        return Math.max(0L,Math.round(points * safeMultiplier));
    }
}