package org.moboxmc.MoBoxGame.DeathSwap.World;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class GameRuleCompatibilityTest {
    @Test
    public void advanceTimeUsesNewNameBeforeLegacyAlias() {
        String[] candidates = GameRuleCompatibility.candidates(GameRuleCompatibility.ADVANCE_TIME);
        assertEquals("advanceTime",candidates[0]);
        assertTrue(contains(candidates,"doDaylightCycle"));
    }

    @Test
    public void legacyAliasesCoverRenamedVanillaRules() {
        assertTrue(contains(GameRuleCompatibility.candidates(GameRuleCompatibility.SPAWN_MOBS),"doMobSpawning"));
        assertTrue(contains(GameRuleCompatibility.candidates(GameRuleCompatibility.ENTITY_DROPS),"doEntityDrops"));
        assertTrue(contains(GameRuleCompatibility.candidates(GameRuleCompatibility.NATURAL_HEALTH_REGENERATION),
                "naturalRegeneration"));
    }

    @Test
    public void unknownRuleFallsBackToItself() {
        String[] candidates = GameRuleCompatibility.candidates("customRule");
        assertEquals(1,candidates.length);
        assertEquals("customRule",candidates[0]);
    }

    private boolean contains(String[] values,String expected) {
        for (int i = 0; i < values.length; i++) {
            if (expected.equals(values[i])) {
                return true;
            }
        }
        return false;
    }
}