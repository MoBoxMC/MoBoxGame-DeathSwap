package org.moboxmc.MoBoxGame.DeathSwap.Integration;

import org.moboxmc.MoBoxGame.Lib.MoBoxGameLib;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.GameFinishedPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.ReturnToLobbyPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.ProtocolException;

import java.util.UUID;

/**
 * 通过 Lib 消息总线向代理发送比赛结束和返回大厅消息。
 */
public final class ProxyBridge {
    private final MoBoxGameLib lib;
    private final LibLogger logger;

    public ProxyBridge(MoBoxGameLib lib) {
        if (lib == null) {
            throw new IllegalArgumentException("Lib 不能为空");
        }
        this.lib = lib;
        this.logger = lib.getPlatform().getLogger();
    }

    public boolean sendGameFinished(GameFinishedPayload payload,UUID sender) {
        if (payload == null || sender == null) {
            return false;
        }
        try {
            NetworkMessage message = NetworkMessage.create(MessageType.GAME_FINISHED,lib.getServerId(),"proxy");
            message.setPayload(lib.getPayloadCodec().encode(payload));
            return lib.getMessageBus().sendToProxy(sender,message);
        } catch (ProtocolException e) {
            logger.error("GameFinished 载荷编码失败",e);
            return false;
        }
    }

    public boolean returnToLobby(UUID playerId,String reason) {
        if (playerId == null) {
            return false;
        }
        try {
            ReturnToLobbyPayload payload = new ReturnToLobbyPayload();
            payload.setPlayerUuid(playerId);
            payload.setReason(reason);
            NetworkMessage message = NetworkMessage.create(MessageType.RETURN_TO_LOBBY,lib.getServerId(),"proxy");
            message.setPayload(lib.getPayloadCodec().encode(payload));
            return lib.getMessageBus().sendToProxy(playerId,message);
        } catch (ProtocolException e) {
            logger.error("ReturnToLobby 载荷编码失败",e);
            return false;
        }
    }
}