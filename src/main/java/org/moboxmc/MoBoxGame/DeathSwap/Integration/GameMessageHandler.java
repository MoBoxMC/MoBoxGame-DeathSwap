package org.moboxmc.MoBoxGame.DeathSwap.Integration;

import org.moboxmc.MoBoxGame.DeathSwap.Game.GameManager;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageHandler;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerLeaveGamePayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.PayloadCodec;
import org.moboxmc.MoBoxGame.Lib.Protocol.ProtocolException;

/**
 * 接收 Proxy 的进房和主动离开通知。
 *
 * MessageBus 在异步线程分发；纯内存标记在这里立即执行，Bukkit 操作切回主线程。
 */
public final class GameMessageHandler implements MessageHandler {
    private final GameManager manager;
    private final PayloadCodec payloadCodec;
    private final LibLogger logger;

    public GameMessageHandler(GameManager manager,PayloadCodec payloadCodec,LibLogger logger) {
        this.manager = manager;
        this.payloadCodec = payloadCodec;
        this.logger = logger;
    }

    @Override
    public void handle(NetworkMessage message) {
        if (message == null || message.getType() == null) {
            return;
        }
        if (message.getType() == MessageType.PLAYER_CONNECT) {
            handlePlayerConnect(message);
            return;
        }
        if (message.getType() == MessageType.PLAYER_LEAVE_GAME) {
            handlePlayerLeaveGame(message);
        }
    }

    private void handlePlayerConnect(NetworkMessage message) {
        try {
            PlayerConnectPayload payload = payloadCodec.decode(message.getPayload(),PlayerConnectPayload.class);
            manager.registerProxyConnection(payload);
        } catch (ProtocolException e) {
            logger.warn("PLAYER_CONNECT 载荷解析失败：" + e.getMessage());
        }
    }

    private void handlePlayerLeaveGame(NetworkMessage message) {
        try {
            PlayerLeaveGamePayload payload = payloadCodec.decode(message.getPayload(),PlayerLeaveGamePayload.class);
            manager.receivePlayerLeaveGame(payload);
        } catch (ProtocolException e) {
            logger.warn("PLAYER_LEAVE_GAME 载荷解析失败：" + e.getMessage());
        }
    }
}