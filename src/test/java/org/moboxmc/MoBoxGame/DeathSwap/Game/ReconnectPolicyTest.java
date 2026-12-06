package org.moboxmc.MoBoxGame.DeathSwap.Game;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Protocol.GsonPayloadCodec;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerLeaveGamePayload;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReconnectPolicyTest {
    @Test
    public void sameMatchWithinGraceCanRestore() {
        assertTrue(ReconnectPolicy.canRestore(true,"A1B2C3D4","A1B2C3D4",1000L,5000L,10));
    }

    @Test
    public void changedMatchIdCannotRestoreOldMatch() {
        assertFalse(ReconnectPolicy.canRestore(true,"A1B2C3D4","Z9Y8X7W6",1000L,5000L,10));
    }

    @Test
    public void connectAndLeavePayloadsCarryMatchId() throws Exception {
        String matchId = "A1B2C3D4";
        PlayerConnectPayload connect = new PlayerConnectPayload();
        connect.setPlayerUuid(java.util.UUID.randomUUID());
        connect.setGameId("deathswap");
        connect.setRoomId("01");
        connect.setMatchId(matchId);
        connect.setReconnect(true);
        GsonPayloadCodec codec = new GsonPayloadCodec();
        PlayerConnectPayload decodedConnect = codec.decode(codec.encode(connect),PlayerConnectPayload.class);
        assertTrue(decodedConnect.isReconnect());
        assertTrue(matchId.equals(decodedConnect.getMatchId()));

        PlayerLeaveGamePayload leave = new PlayerLeaveGamePayload();
        leave.setPlayerUuid(connect.getPlayerUuid());
        leave.setGameId("deathswap");
        leave.setRoomId("01");
        leave.setMatchId(matchId);
        leave.setReason("lobby");
        PlayerLeaveGamePayload decodedLeave = codec.decode(codec.encode(leave),PlayerLeaveGamePayload.class);
        assertTrue(matchId.equals(decodedLeave.getMatchId()));
        assertTrue("lobby".equals(decodedLeave.getReason()));
    }

    @Test
    public void expiredGraceCannotRestore() {
        assertFalse(ReconnectPolicy.canRestore(false,"A1B2C3D4","A1B2C3D4",1000L,12001L,10));
    }

    @Test
    public void optionalMatchValidationStillRequiresGrace() {
        assertTrue(ReconnectPolicy.canRestore(false,"NEWMATCH","OLDMATCH",1000L,11000L,10));
        assertFalse(ReconnectPolicy.canRestore(false,"NEWMATCH","OLDMATCH",0L,1000L,10));
    }
}