package org.moboxmc.MoBoxGame.DeathSwap.Game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * 纯内存随机交换配对器。
 */
public final class SwapPlanner {
    private SwapPlanner() {
    }

    /**
     * 打乱存活玩家后两两配对。玩家数为奇数时，最后一名本轮不交换。
     */
    public static List<SwapPair> plan(List<UUID> playerIds,Random random) {
        if (playerIds == null || playerIds.size() < 2) {
            return Collections.emptyList();
        }
        if (random == null) {
            throw new IllegalArgumentException("随机源不能为空");
        }
        List<UUID> shuffled = new ArrayList<UUID>(playerIds);
        Collections.shuffle(shuffled,random);
        List<SwapPair> pairs = new ArrayList<SwapPair>(shuffled.size() / 2);
        for (int i = 0; i + 1 < shuffled.size(); i += 2) {
            pairs.add(new SwapPair(shuffled.get(i),shuffled.get(i + 1)));
        }
        return pairs;
    }
}