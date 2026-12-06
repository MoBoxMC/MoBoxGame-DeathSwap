package org.moboxmc.MoBoxGame.DeathSwap.game;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SwapPlannerTest {
    @Test
    public void evenPlayersArePairedWithoutDuplicates() {
        List<UUID> players = players(10);
        List<SwapPair> pairs = SwapPlanner.plan(players,new Random(20261206L));
        assertEquals(5,pairs.size());
        Set<UUID> seen = new HashSet<UUID>();
        for (SwapPair pair : pairs) {
            assertTrue(seen.add(pair.getFirst()));
            assertTrue(seen.add(pair.getSecond()));
        }
        assertEquals(new HashSet<UUID>(players),seen);
    }

    @Test
    public void oddPlayersLeaveExactlyOneUnpaired() {
        List<UUID> players = players(5);
        List<SwapPair> pairs = SwapPlanner.plan(players,new Random(7L));
        assertEquals(2,pairs.size());
        Set<UUID> seen = new HashSet<UUID>();
        for (SwapPair pair : pairs) {
            seen.add(pair.getFirst());
            seen.add(pair.getSecond());
        }
        assertEquals(4,seen.size());
        assertTrue(players.containsAll(seen));
    }

    @Test
    public void fewerThanTwoPlayersProduceNoPairs() {
        assertTrue(SwapPlanner.plan(new ArrayList<UUID>(),new Random(1L)).isEmpty());
        List<UUID> one = players(1);
        assertTrue(SwapPlanner.plan(one,new Random(1L)).isEmpty());
    }

    private List<UUID> players(int count) {
        List<UUID> result = new ArrayList<UUID>();
        for (int i = 0; i < count; i++) {
            result.add(UUID.fromString(String.format("00000000-0000-0000-0000-%012d",i + 1)));
        }
        return result;
    }
}