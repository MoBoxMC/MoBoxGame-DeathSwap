package org.moboxmc.MoBoxGame.DeathSwap.World;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Spigot 26.3 新旧 GameRule 名称兼容表。
 *
 * 业务代码只通过字符串和反射访问 GameRule，避免编译期常量在服务端缺失时触发 NoSuchFieldError。
 */
public final class GameRuleCompatibility {
    public static final String ADVANCE_TIME = "advanceTime";
    public static final String ADVANCE_WEATHER = "advanceWeather";
    public static final String SPAWN_MOBS = "spawnMobs";
    public static final String ENTITY_DROPS = "entityDrops";
    public static final String MOB_GRIEFING = "mobGriefing";
    public static final String FALL_DAMAGE = "fallDamage";
    public static final String NATURAL_HEALTH_REGENERATION = "naturalHealthRegeneration";
    public static final String KEEP_INVENTORY = "keepInventory";
    public static final String SHOW_DEATH_MESSAGES = "showDeathMessages";
    public static final String IMMEDIATE_RESPAWN = "immediateRespawn";

    private static final Map<String,String[]> CANDIDATES;

    static {
        CANDIDATES = new LinkedHashMap<String,String[]>();
        CANDIDATES.put(ADVANCE_TIME,new String[]{ADVANCE_TIME,"doDaylightCycle"});
        CANDIDATES.put(ADVANCE_WEATHER,new String[]{ADVANCE_WEATHER,"doWeatherCycle"});
        CANDIDATES.put(SPAWN_MOBS,new String[]{SPAWN_MOBS,"doMobSpawning"});
        CANDIDATES.put(ENTITY_DROPS,new String[]{ENTITY_DROPS,"doEntityDrops"});
        CANDIDATES.put(MOB_GRIEFING,new String[]{MOB_GRIEFING});
        CANDIDATES.put(FALL_DAMAGE,new String[]{FALL_DAMAGE});
        CANDIDATES.put(NATURAL_HEALTH_REGENERATION,new String[]{NATURAL_HEALTH_REGENERATION,"naturalRegeneration"});
        CANDIDATES.put(KEEP_INVENTORY,new String[]{KEEP_INVENTORY});
        CANDIDATES.put(SHOW_DEATH_MESSAGES,new String[]{SHOW_DEATH_MESSAGES});
        CANDIDATES.put(IMMEDIATE_RESPAWN,new String[]{IMMEDIATE_RESPAWN});
    }

    private GameRuleCompatibility() {
    }

    public static String[] candidates(String primaryName) {
        String[] source = CANDIDATES.get(primaryName);
        if (source == null) {
            return new String[]{primaryName};
        }
        return source.clone();
    }
}