package org.moboxmc.MoBoxGame.DeathSwap.World;

import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.moboxmc.MoBoxGame.DeathSwap.Config.DeathSwapSettings;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 单房间世界规则和出生点控制。
 *
 * GameRule 只通过字符串 API 或反射访问，不直接引用版本相关常量。
 */
public final class WorldController {
    private final World world;
    private final LibLogger logger;
    private final Random random;
    private final Method stringGetRuleMethod;
    private final Method stringSetRuleMethod;
    private final Method typedGetRuleMethod;
    private final Method typedSetRuleMethod;
    private final Method gameRuleGetByNameMethod;
    private final Map<String,String> resolvedRuleNames;
    private final Map<String,String> originalRuleValues;
    private volatile DeathSwapSettings settings;

    private boolean originalPvp;
    private Difficulty originalDifficulty;

    public WorldController(World world,LibLogger logger,DeathSwapSettings settings) {
        if (world == null) {
            throw new IllegalArgumentException("游戏世界不能为空");
        }
        this.world = world;
        this.logger = logger;
        this.settings = settings;
        this.random = new Random();
        this.stringGetRuleMethod = findMethod(World.class,"getGameRuleValue",String.class);
        this.stringSetRuleMethod = findMethod(World.class,"setGameRuleValue",String.class,String.class);
        this.typedGetRuleMethod = findMethod(World.class,"getGameRuleValue",GameRule.class);
        this.typedSetRuleMethod = findMethod(World.class,"setGameRule",GameRule.class,Object.class);
        this.gameRuleGetByNameMethod = findMethod(GameRule.class,"getByName",String.class);
        this.resolvedRuleNames = new LinkedHashMap<String,String>();
        this.originalRuleValues = new LinkedHashMap<String,String>();
        captureOriginal();
    }

    private void captureOriginal() {
        originalPvp = world.getPVP();
        originalDifficulty = world.getDifficulty();
        registerRule(GameRuleCompatibility.ADVANCE_TIME);
        registerRule(GameRuleCompatibility.ADVANCE_WEATHER);
        registerRule(GameRuleCompatibility.SPAWN_MOBS);
        registerRule(GameRuleCompatibility.ENTITY_DROPS);
        registerRule(GameRuleCompatibility.MOB_GRIEFING);
        registerRule(GameRuleCompatibility.FALL_DAMAGE);
        registerRule(GameRuleCompatibility.NATURAL_HEALTH_REGENERATION);
        registerRule(GameRuleCompatibility.KEEP_INVENTORY);
        registerRule(GameRuleCompatibility.SHOW_DEATH_MESSAGES);
        registerRule(GameRuleCompatibility.IMMEDIATE_RESPAWN);
    }

    private void registerRule(String primaryName) {
        String resolved = resolveRuleName(primaryName);
        resolvedRuleNames.put(primaryName,resolved);
        String value = readRule(resolved);
        if (value != null) {
            originalRuleValues.put(primaryName,value);
        }
    }

    public World getWorld() {
        return world;
    }

    public void setSettings(DeathSwapSettings settings) {
        if (settings != null) {
            this.settings = settings;
        }
    }

    public void applyWaitingRules() {
        applyConfiguredRules();
        setPvp(false);
        setDifficulty(settings.getWaitingDifficulty(),Difficulty.PEACEFUL);
    }

    public void applyRunningRules() {
        applyConfiguredRules();
        setPvp(false);
        setDifficulty(settings.getRunningDifficulty(),Difficulty.HARD);
    }

    public void enablePvp() {
        if (settings.isPvpDuringRunning()) {
            setPvp(true);
        }
    }

    public void disablePvp() {
        setPvp(false);
    }

    private void applyConfiguredRules() {
        setRule(GameRuleCompatibility.ADVANCE_TIME,settings.isAdvanceTime());
        setRule(GameRuleCompatibility.ADVANCE_WEATHER,settings.isAdvanceWeather());
        setRule(GameRuleCompatibility.SPAWN_MOBS,settings.isSpawnMobs());
        setRule(GameRuleCompatibility.ENTITY_DROPS,settings.isEntityDrops());
        setRule(GameRuleCompatibility.MOB_GRIEFING,settings.isMobGriefing());
        setRule(GameRuleCompatibility.FALL_DAMAGE,settings.isFallDamage());
        setRule(GameRuleCompatibility.NATURAL_HEALTH_REGENERATION,settings.isNaturalRegeneration());
        setRule(GameRuleCompatibility.KEEP_INVENTORY,settings.isKeepInventory());
        setRule(GameRuleCompatibility.SHOW_DEATH_MESSAGES,settings.isShowDeathMessages());
        setRule(GameRuleCompatibility.IMMEDIATE_RESPAWN,settings.isImmediateRespawn());
    }

    private void setRule(String primaryName,boolean enabled) {
        String resolvedName = resolvedRuleNames.get(primaryName);
        if (resolvedName == null) {
            resolvedName = primaryName;
        }
        if (!writeRule(resolvedName,String.valueOf(enabled))) {
            logger.warn("服务端不支持 GameRule " + resolvedName + "，已跳过该规则");
        }
    }

    private String resolveRuleName(String primaryName) {
        String[] candidates = GameRuleCompatibility.candidates(primaryName);
        for (int i = 0; i < candidates.length; i++) {
            try {
                if (world.isGameRule(candidates[i])) {
                    return candidates[i];
                }
            } catch (RuntimeException exception) {
                logger.warn("检查 GameRule " + candidates[i] + " 失败：" + exception.getMessage());
            }
        }
        return candidates.length == 0 ? primaryName : candidates[0];
    }

    private String readRule(String ruleName) {
        if (stringGetRuleMethod != null) {
            try {
                Object value = stringGetRuleMethod.invoke(world,ruleName);
                return value == null ? null : String.valueOf(value);
            } catch (Exception exception) {
                logger.debug("字符串 GameRule 读取失败：" + ruleName + " / " + exception.getMessage());
            }
        }
        Object rule = resolveGameRuleObject(ruleName);
        if (rule != null && typedGetRuleMethod != null) {
            try {
                Object value = typedGetRuleMethod.invoke(world,rule);
                return value == null ? null : String.valueOf(value);
            } catch (Exception exception) {
                logger.warn("GameRule 读取失败：" + ruleName + " / " + exception.getMessage());
            }
        }
        return null;
    }

    private boolean writeRule(String ruleName,String value) {
        if (stringSetRuleMethod != null) {
            try {
                Object result = stringSetRuleMethod.invoke(world,ruleName,value);
                if (!(result instanceof Boolean) || ((Boolean)result).booleanValue()) {
                    return true;
                }
            } catch (Exception exception) {
                logger.debug("字符串 GameRule 写入失败：" + ruleName + " / " + exception.getMessage());
            }
        }
        Object rule = resolveGameRuleObject(ruleName);
        if (rule != null && typedSetRuleMethod != null) {
            try {
                Object result = typedSetRuleMethod.invoke(world,rule,Boolean.valueOf(value));
                return !(result instanceof Boolean) || ((Boolean)result).booleanValue();
            } catch (Exception exception) {
                logger.warn("GameRule 写入失败：" + ruleName + " / " + exception.getMessage());
            }
        }
        return false;
    }

    private Object resolveGameRuleObject(String ruleName) {
        if (gameRuleGetByNameMethod == null) {
            return null;
        }
        try {
            return gameRuleGetByNameMethod.invoke(null,ruleName);
        } catch (Exception exception) {
            logger.debug("GameRule 对象解析失败：" + ruleName + " / " + exception.getMessage());
            return null;
        }
    }

    private Method findMethod(Class<?> type,String name,Class<?>... parameterTypes) {
        try {
            return type.getMethod(name,parameterTypes);
        } catch (NoSuchMethodException exception) {
            return null;
        }
    }

    private void setDifficulty(String name,Difficulty fallback) {
        Difficulty difficulty = fallback;
        try {
            if (name != null) {
                difficulty = Difficulty.valueOf(name.trim().toUpperCase());
            }
        } catch (IllegalArgumentException e) {
            logger.warn("未知世界难度 " + name + "，本阶段使用 " + fallback.name());
        }
        world.setDifficulty(difficulty);
    }

    private void setPvp(boolean enabled) {
        world.setPVP(enabled);
    }

    public Location waitingSpawn() {
        if (settings.isWaitingUseWorldSpawn()) {
            Location location = world.getSpawnLocation().clone();
            return safeY(location.getBlockX(),location.getBlockZ(),location);
        }
        return safeY((int)Math.floor(settings.getWaitingX()),(int)Math.floor(settings.getWaitingZ()),
                new Location(world,settings.getWaitingX(),settings.getWaitingY(),settings.getWaitingZ(),0.0F,0.0F));
    }

    public List<Location> createStartSpawns(int count) {
        List<Location> locations = new ArrayList<Location>(count);
        double rotation = random.nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < count; i++) {
            double angle = rotation + (Math.PI * 2.0D * i / Math.max(1,count));
            double radius = settings.getSpawnRadius() * (0.70D + random.nextDouble() * 0.30D);
            double x = settings.getCenterX() + Math.cos(angle) * radius;
            double z = settings.getCenterZ() + Math.sin(angle) * radius;
            Location base = new Location(world,x,settings.getCenterY(),z,
                    random.nextFloat() * 360.0F,0.0F);
            locations.add(safeY((int)Math.floor(x),(int)Math.floor(z),base));
        }
        return locations;
    }

    private Location safeY(int blockX,int blockZ,Location fallback) {
        if (!settings.isFindSafeY()) {
            Location location = fallback.clone();
            location.add(0.0D,0.1D,0.0D);
            return location;
        }
        int y = world.getHighestBlockAt(blockX,blockZ).getY() + 1;
        return new Location(world,blockX + 0.5D,y + 0.1D,blockZ + 0.5D,
                fallback.getYaw(),fallback.getPitch());
    }

    public void restoreOriginal() {
        world.setPVP(originalPvp);
        if (originalDifficulty != null) {
            world.setDifficulty(originalDifficulty);
        }
        for (Map.Entry<String,String> entry : originalRuleValues.entrySet()) {
            String resolvedName = resolvedRuleNames.get(entry.getKey());
            if (resolvedName != null) {
                writeRule(resolvedName,entry.getValue());
            }
        }
    }
}