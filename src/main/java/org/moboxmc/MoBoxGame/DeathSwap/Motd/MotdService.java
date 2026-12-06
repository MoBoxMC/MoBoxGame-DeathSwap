package org.moboxmc.MoBoxGame.DeathSwap.Motd;

import org.bukkit.Bukkit;
import org.moboxmc.MoBoxGame.DeathSwap.Config.DeathSwapSettings;
import org.moboxmc.MoBoxGame.DeathSwap.Game.GamePhase;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Model.GameState;
import org.moboxmc.MoBoxGame.Lib.Model.MotdStatus;
import org.moboxmc.MoBoxGame.Lib.Model.ServerType;
import org.moboxmc.MoBoxGame.Lib.Motd.MotdCodec;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

/**
 * 使用 MoBoxGame-Lib 的 MOTD 机器行协议发布单房间状态。
 */
public final class MotdService {
    private final MotdCodec codec;
    private final MessageService messages;
    private final LibLogger logger;
    private final LibApi lib;
    private volatile DeathSwapSettings settings;

    public MotdService(MotdCodec codec,MessageService messages,LibLogger logger,DeathSwapSettings settings,LibApi lib) {
        this.codec = codec;
        this.messages = messages;
        this.logger = logger;
        this.lib = lib;
        this.settings = settings;
    }

    public void setSettings(DeathSwapSettings settings) {
        if (settings != null) {
            this.settings = settings;
        }
    }

    public void update(GamePhase phase,String matchId,int online) {
        publish(phase,matchId,online,settings.getMaxPlayers());
    }

    public void offline(String matchId) {
        publish(GamePhase.WAITING,matchId,0,settings.getMaxPlayers());
        if (!lib.isMotdEnabled()) {
            return;
        }
        try {
            MotdStatus status = createStatus(GameState.OFFLINE,matchId,0,settings.getMaxPlayers());
            Bukkit.getServer().setMotd(messages.get("motd.offline") + "\n" + codec.encode(status));
        } catch (RuntimeException e) {
            logger.warn("发布离线 MOTD 失败：" + e.getMessage());
        }
    }

    private void publish(GamePhase phase,String matchId,int online,int configuredMax) {
        if (!lib.isMotdEnabled()) {
            return;
        }
        int safeOnline = Math.max(0,online);
        int max = Math.max(safeOnline,Math.max(1,configuredMax));
        try {
            MotdStatus status = createStatus(toState(phase),matchId,safeOnline,max);
            String human = messages.get(humanKey(phase));
            if (lib.isMotdMachineLineEnabled()) {
                Bukkit.getServer().setMotd(human + "\n" + codec.encode(status));
            } else {
                Bukkit.getServer().setMotd(human);
            }
        } catch (RuntimeException e) {
            logger.warn("发布 MOTD 失败：" + e.getMessage());
        }
    }

    private MotdStatus createStatus(GameState state,String matchId,int online,int max) {
        MotdStatus status = new MotdStatus();
        status.setServerType(ServerType.GAME);
        status.setGameId("deathswap");
        status.setRoomId(settings.getRoomId());
        status.setState(state);
        status.setOnline(online);
        status.setReserved(0);
        status.setMax(max);
        status.setMapId(settings.getMapId());
        status.setMatchId(matchId);
        return status;
    }

    private String humanKey(GamePhase phase) {
        if (phase == GamePhase.COUNTDOWN) {
            return "motd.countdown";
        }
        if (phase == GamePhase.RUNNING) {
            return "motd.running";
        }
        if (phase == GamePhase.ENDING) {
            return "motd.ending";
        }
        if (phase == GamePhase.RESETTING) {
            return "motd.resetting";
        }
        return "motd.waiting";
    }

    private GameState toState(GamePhase phase) {
        if (phase == GamePhase.COUNTDOWN) {
            return GameState.COUNTDOWN;
        }
        if (phase == GamePhase.RUNNING) {
            return GameState.RUNNING;
        }
        if (phase == GamePhase.ENDING) {
            return GameState.ENDING;
        }
        if (phase == GamePhase.RESETTING) {
            return GameState.RESETTING;
        }
        return GameState.WAITING;
    }
}