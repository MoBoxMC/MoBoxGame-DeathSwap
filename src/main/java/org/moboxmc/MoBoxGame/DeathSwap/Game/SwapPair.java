package org.moboxmc.MoBoxGame.DeathSwap.Game;

import java.util.UUID;

/**
 * 一次随机配对交换的两名玩家。
 */
public final class SwapPair {
    private final UUID first;
    private final UUID second;

    public SwapPair(UUID first,UUID second) {
        if (first == null || second == null) {
            throw new IllegalArgumentException("交换玩家不能为空");
        }
        if (first.equals(second)) {
            throw new IllegalArgumentException("交换玩家不能相同");
        }
        this.first = first;
        this.second = second;
    }

    public UUID getFirst() {
        return first;
    }

    public UUID getSecond() {
        return second;
    }
}