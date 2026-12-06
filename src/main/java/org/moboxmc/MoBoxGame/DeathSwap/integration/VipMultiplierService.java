package org.moboxmc.MoBoxGame.DeathSwap.integration;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.DeathSwap.game.PointCalculator;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.VIP.API.VipApi;
import org.moboxmc.MoBoxGame.VIP.API.VipApiProvider;

import java.util.UUID;

/**
 * MoBoxGame-VIP 可选倍率适配。
 */
public final class VipMultiplierService {
    private final Plugin plugin;
    private final LibLogger logger;
    private final VipApi api;

    public VipMultiplierService(Plugin plugin,LibLogger logger) {
        this.plugin = plugin;
        this.logger = logger;
        VipApi loaded = null;
        try {
            if (plugin.getServer().getPluginManager().isPluginEnabled("MoBoxGame-VIP")) {
                loaded = VipApiProvider.get();
                if (loaded == null) {
                    loaded = Bukkit.getServicesManager().load(VipApi.class);
                }
            }
        } catch (Throwable throwable) {
            logger.warn("无法读取 MoBoxGame-VIP API：" + throwable.getMessage());
        }
        this.api = loaded;
        if (api != null) {
            logger.info("已接入 MoBoxGame-VIP 倍率 API " + VipApi.API_VERSION);
        } else {
            logger.warn("未检测到 MoBoxGame-VIP，死亡交换积分按 1.0 倍率结算");
        }
    }

    public boolean isAvailable() {
        return api != null;
    }

    public long apply(UUID uuid,long points,boolean enabled) {
        if (!enabled || api == null || uuid == null || points <= 0L) {
            return points;
        }
        try {
            double multiplier = api.getMultiplier(uuid);
            if (multiplier <= 0.0D) {
                multiplier = 1.0D;
            }
            return PointCalculator.applyMultiplier(points,multiplier);
        } catch (Throwable throwable) {
            logger.warn("读取玩家 " + uuid + " VIP 倍率失败，使用 1.0 倍率：" + throwable.getMessage());
            return points;
        }
    }
}