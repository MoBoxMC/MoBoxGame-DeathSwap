package org.moboxmc.MoBoxGame.DeathSwap.integration;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.DeathSwap.game.Participant;
import org.moboxmc.MoBoxGame.Level.api.MoBoxGameLevelApi;
import org.moboxmc.MoBoxGame.Level.api.PointChangeCallback;
import org.moboxmc.MoBoxGame.Level.api.PointChangeResult;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

import java.util.UUID;

/**
 * MoBoxGame-Level 可选积分结算适配。
 */
public final class LevelPointService {
    private static final String SOURCE = "MoBoxGame-DeathSwap";
    private final Plugin plugin;
    private final LibLogger logger;
    private final MoBoxGameLevelApi api;

    public LevelPointService(Plugin plugin,LibLogger logger) {
        this.plugin = plugin;
        this.logger = logger;
        MoBoxGameLevelApi loaded = null;
        try {
            if (plugin.getServer().getPluginManager().isPluginEnabled("MoBoxGame-Level")) {
                loaded = Bukkit.getServicesManager().load(MoBoxGameLevelApi.class);
            }
        } catch (Throwable throwable) {
            logger.warn("无法读取 MoBoxGame-Level API：" + throwable.getMessage());
        }
        this.api = loaded;
        if (api != null) {
            logger.info("已接入 MoBoxGame-Level 积分 API " + api.getApiVersion());
        } else {
            logger.warn("未检测到 MoBoxGame-Level，死亡交换积分将不结算");
        }
    }

    public boolean isAvailable() {
        return api != null;
    }

    public void award(final Participant participant,final long points,final String matchId) {
        if (api == null || participant == null || points <= 0L) {
            return;
        }
        final UUID uuid = participant.getUuid();
        final String playerName = participant.getName();
        final String key = "MoBoxGame-DeathSwap:" + matchId + ":" + uuid + ":match";
        try {
            api.changePointsAsync(uuid,playerName,points,key,"死亡交换比赛结算",SOURCE,new PointChangeCallback() {
                @Override
                public void onResult(PointChangeResult result) {
                    if (result == null) {
                        logger.warn("玩家 " + playerName + " 的积分结算没有返回结果");
                        return;
                    }
                    logger.info("玩家 " + playerName + " 积分结算 " + result.getStatus().name()
                            + "，实际变更 " + result.getAppliedAmount());
                }

                @Override
                public void onFailure(Throwable throwable) {
                    logger.error("玩家 " + playerName + " 的积分结算失败",throwable);
                }
            });
        } catch (Throwable throwable) {
            logger.error("提交玩家 " + playerName + " 的积分结算失败",throwable);
        }
    }
}