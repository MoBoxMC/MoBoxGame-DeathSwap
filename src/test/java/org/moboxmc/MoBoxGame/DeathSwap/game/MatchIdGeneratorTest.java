package org.moboxmc.MoBoxGame.DeathSwap.game;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Model.GameState;
import org.moboxmc.MoBoxGame.Lib.Model.MotdStatus;
import org.moboxmc.MoBoxGame.Lib.Model.ServerType;
import org.moboxmc.MoBoxGame.Lib.Motd.DefaultMotdCodec;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MatchIdGeneratorTest {
    @Test
    public void generatedIdsAreEightCharacterUpperBase36() {
        Set<String> values = new HashSet<String>();
        for (int i = 0; i < 100; i++) {
            String value = MatchIdGenerator.next();
            assertEquals(8,value.length());
            assertTrue(MatchIdGenerator.isValid(value));
            values.add(value);
        }
        assertTrue(values.size() > 95);
    }

    @Test
    public void libMotdCodecPublishesMatchIdTailField() {
        String matchId = MatchIdGenerator.next();
        MotdStatus status = new MotdStatus();
        status.setServerType(ServerType.GAME);
        status.setGameId("deathswap");
        status.setRoomId("01");
        status.setState(GameState.RUNNING);
        status.setOnline(4);
        status.setReserved(0);
        status.setMax(12);
        status.setMapId("deathswap");
        status.setMatchId(matchId);
        String line = new DefaultMotdCodec().encode(status);
        assertTrue(line.endsWith("|" + matchId));
        assertEquals(10,line.split("\\|",-1).length);
    }

    @Test
    public void validatorRejectsWrongLengthOrLowercase() {
        assertFalse(MatchIdGenerator.isValid(null));
        assertFalse(MatchIdGenerator.isValid("ABC"));
        assertFalse(MatchIdGenerator.isValid("abcdefgh"));
        assertFalse(MatchIdGenerator.isValid("ABCD-EFG"));
        assertTrue(MatchIdGenerator.isValid("A1B2C3D4"));
    }
}