package org.moboxmc.MoBoxGame.DeathSwap.game;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PointCalculatorTest {
    @Test
    public void winnerReceivesParticipationKillsAndWinnerPoints() {
        assertEquals(35L,PointCalculator.base(5L,5L,20L,2L,true));
    }

    @Test
    public void loserDoesNotReceiveWinnerPoints() {
        assertEquals(15L,PointCalculator.base(5L,5L,20L,2L,false));
    }

    @Test
    public void multiplierUsesHalfUpRounding() {
        assertEquals(13L,PointCalculator.applyMultiplier(11L,1.15D));
        assertEquals(0L,PointCalculator.applyMultiplier(0L,2.0D));
    }
}