package org.moboxmc.MoBoxGame.DeathSwap.World;

import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.moboxmc.MoBoxGame.DeathSwap.Config.DeathSwapSettings;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 单房间世界规则和出生点控制。
 */
public final class WorldController {
    private final World world;
    private final LibLogger logger;
    private final Random random;
    private volatile DeathSwapSettings settings;

    private boolean originalPvp;
    private Difficulty originalDifficulty;
    private Boolean originalAdvanceTime;
    private Boolean originalAdvanceWeather;
    private Boolean originalSpawnMobs;
    private Boolean originalEntityDrops;
    private Boolean originalMobGriefing;
    private Boolean originalFallDamage;
    private Boolean originalNaturalRegeneration;
    private Boolean originalKeepInventory;
    private Boolean originalShowDeathMessages;
    private Boolean originalImmediateRespawn;
    private Boolean originalPvpRule;

    public WorldController(World world,LibLogger logger,DeathSwapSettings settings) {
        if (world == null) {
            throw new IllegalArgumentException("游戏世界不能为空");
        }
        this.world = world;
        this.logger = logger;
        this.settings = settings;
        this.random = new Random();
        captureOriginal();
    }

    private void captureOriginal() {
        originalPvp = world.getPVP();
        originalDifficulty = world.getDifficulty();
        originalAdvanceTime = world.getGameRuleValue(GameRule.ADVANCE_TIME);
        originalAdvanceWeather = world.getGameRuleValue(GameRule.ADVANCE_WEATHER);
        originalSpawnMobs = world.getGameRuleValue(GameRule.SPAWN_MOBS);
        originalEntityDrops = world.getGameRuleValue(GameRule.ENTITY_DROPS);
        originalMobGriefing = world.getGameRuleValue(GameRule.MOB_GRIEFING);
        originalFallDamage = world.getGameRuleValue(GameRule.FALL_DAMAGE);
        originalNaturalRegeneration = world.getGameRuleValue(GameRule.NATURAL_HEALTH_REGENERATION);
        originalKeepInventory = world.getGameRuleValue(GameRule.KEEP_INVENTORY);
        originalShowDeathMessages = world.getGameRuleValue(GameRule.SHOW_DEATH_MESSAGES);
        originalImmediateRespawn = world.getGameRuleValue(GameRule.IMMEDIATE_RESPAWN);
        originalPvpRule = world.getGameRuleValue(GameRule.PVP);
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
        world.setGameRule(GameRule.ADVANCE_TIME,Boolean.valueOf(settings.isAdvanceTime()));
        world.setGameRule(GameRule.ADVANCE_WEATHER,Boolean.valueOf(settings.isAdvanceWeather()));
        world.setGameRule(GameRule.SPAWN_MOBS,Boolean.valueOf(settings.isSpawnMobs()));
        world.setGameRule(GameRule.ENTITY_DROPS,Boolean.valueOf(settings.isEntityDrops()));
        world.setGameRule(GameRule.MOB_GRIEFING,Boolean.valueOf(settings.isMobGriefing()));
        world.setGameRule(GameRule.FALL_DAMAGE,Boolean.valueOf(settings.isFallDamage()));
        world.setGameRule(GameRule.NATURAL_HEALTH_REGENERATION,Boolean.valueOf(settings.isNaturalRegeneration()));
        world.setGameRule(GameRule.KEEP_INVENTORY,Boolean.valueOf(settings.isKeepInventory()));
        world.setGameRule(GameRule.SHOW_DEATH_MESSAGES,Boolean.valueOf(settings.isShowDeathMessages()));
        world.setGameRule(GameRule.IMMEDIATE_RESPAWN,Boolean.valueOf(settings.isImmediateRespawn()));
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
        world.setGameRule(GameRule.PVP,Boolean.valueOf(enabled));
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
        restore(GameRule.ADVANCE_TIME,originalAdvanceTime);
        restore(GameRule.ADVANCE_WEATHER,originalAdvanceWeather);
        restore(GameRule.SPAWN_MOBS,originalSpawnMobs);
        restore(GameRule.ENTITY_DROPS,originalEntityDrops);
        restore(GameRule.MOB_GRIEFING,originalMobGriefing);
        restore(GameRule.FALL_DAMAGE,originalFallDamage);
        restore(GameRule.NATURAL_HEALTH_REGENERATION,originalNaturalRegeneration);
        restore(GameRule.KEEP_INVENTORY,originalKeepInventory);
        restore(GameRule.SHOW_DEATH_MESSAGES,originalShowDeathMessages);
        restore(GameRule.IMMEDIATE_RESPAWN,originalImmediateRespawn);
        restore(GameRule.PVP,originalPvpRule);
    }

    private void restore(GameRule<Boolean> rule,Boolean value) {
        if (value != null) {
            world.setGameRule(rule,value);
        }
    }
}