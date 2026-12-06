package org.moboxmc.MoBoxGame.DeathSwap.Config;

import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.ConfigException;

/**
 * 死亡交换第一版配置快照。
 */
public final class DeathSwapSettings {
    private final int configVersion;
    private final String serverId;
    private final String roomId;
    private final String mapId;

    private final int minPlayers;
    private final int maxPlayers;
    private final int countdownSeconds;
    private final int reconnectGraceSeconds;
    private final boolean requireMatchIdReconnect;
    private final int safeTimeSeconds;
    private final int swapIntervalMinSeconds;
    private final int swapIntervalMaxSeconds;
    private final int swapWarningSeconds;
    private final int titleFadeInTicks;
    private final int titleStayTicks;
    private final int titleFadeOutTicks;
    private final boolean denyDamageDuringSafeTime;
    private final int endingDelaySeconds;
    private final int resetDelaySeconds;

    private final String worldName;
    private final double centerX;
    private final double centerY;
    private final double centerZ;
    private final double spawnRadius;
    private final boolean findSafeY;
    private final boolean waitingUseWorldSpawn;
    private final double waitingX;
    private final double waitingY;
    private final double waitingZ;

    private final boolean pvpDuringRunning;
    private final String waitingDifficulty;
    private final String runningDifficulty;
    private final boolean advanceTime;
    private final boolean advanceWeather;
    private final boolean spawnMobs;
    private final boolean entityDrops;
    private final boolean mobGriefing;
    private final boolean fallDamage;
    private final boolean naturalRegeneration;
    private final boolean keepInventory;
    private final boolean showDeathMessages;
    private final boolean immediateRespawn;

    private final String soundWarning;
    private final String soundCountdown;
    private final String soundSwapped;
    private final String soundDeath;
    private final String soundWinner;

    private final boolean pointsEnabled;
    private final long pointsParticipation;
    private final long pointsPerKill;
    private final long pointsWinner;
    private final boolean vipMultiplierEnabled;

    private final boolean motdEnabled;
    private final boolean motdMachineLineEnabled;
    private final boolean gameFinishedEnabled;
    private final boolean playerLeaveGameEnabled;
    private final boolean legacyPlayerLeaveWithoutMatchId;
    private final boolean returnToLobbyEnabled;
    private final String returnToLobbyReason;

    private DeathSwapSettings(Config config) {
        this.configVersion = config.getInt("config-version",config.getInt("configVersion",1));
        this.serverId = required(config.getString("server-id",config.getString("serverId","deathswap-01")),"server-id");
        this.roomId = safeField(config.getString("room.id","01"),"room.id");
        this.mapId = safeField(config.getString("room.map-id","deathswap"),"room.map-id");

        this.minPlayers = config.getInt("game.min-players",4);
        this.maxPlayers = config.getInt("game.max-players",12);
        this.countdownSeconds = config.getInt("game.countdown-seconds",30);
        this.reconnectGraceSeconds = config.getInt("game.reconnect-grace-seconds",180);
        this.requireMatchIdReconnect = config.getBoolean("reconnect.require-match-id",true);
        this.safeTimeSeconds = config.getInt("swap.safe-time-seconds",120);
        this.swapIntervalMinSeconds = config.getInt("swap.interval-min-seconds",60);
        this.swapIntervalMaxSeconds = config.getInt("swap.interval-max-seconds",120);
        this.swapWarningSeconds = config.getInt("swap.warning-seconds",10);
        this.titleFadeInTicks = config.getInt("swap.title.fade-in-ticks",5);
        this.titleStayTicks = config.getInt("swap.title.stay-ticks",30);
        this.titleFadeOutTicks = config.getInt("swap.title.fade-out-ticks",10);
        this.denyDamageDuringSafeTime = config.getBoolean("swap.deny-damage-during-safe-time",true);
        this.endingDelaySeconds = config.getInt("lifecycle.ending-seconds",10);
        this.resetDelaySeconds = config.getInt("lifecycle.reset-seconds",5);

        this.worldName = required(config.getString("arena.world","world"),"arena.world");
        this.centerX = config.getInt("arena.center.x",0) + 0.5D;
        this.centerY = config.getInt("arena.center.y",100);
        this.centerZ = config.getInt("arena.center.z",0) + 0.5D;
        this.spawnRadius = config.getInt("arena.spawn-radius",12);
        this.findSafeY = config.getBoolean("arena.find-safe-y",true);
        this.waitingUseWorldSpawn = config.getBoolean("arena.waiting-spawn.use-world-spawn",true);
        this.waitingX = config.getInt("arena.waiting-spawn.x",0) + 0.5D;
        this.waitingY = config.getInt("arena.waiting-spawn.y",100);
        this.waitingZ = config.getInt("arena.waiting-spawn.z",0) + 0.5D;

        this.pvpDuringRunning = config.getBoolean("world.pvp-during-running",true);
        this.waitingDifficulty = config.getString("world.waiting-difficulty","PEACEFUL");
        this.runningDifficulty = config.getString("world.running-difficulty","HARD");
        this.advanceTime = config.getBoolean("world.game-rules.advance-time",false);
        this.advanceWeather = config.getBoolean("world.game-rules.advance-weather",false);
        this.spawnMobs = config.getBoolean("world.game-rules.spawn-mobs",false);
        this.entityDrops = config.getBoolean("world.game-rules.entity-drops",true);
        this.mobGriefing = config.getBoolean("world.game-rules.mob-griefing",false);
        this.fallDamage = config.getBoolean("world.game-rules.fall-damage",true);
        this.naturalRegeneration = config.getBoolean("world.game-rules.natural-regeneration",true);
        this.keepInventory = config.getBoolean("world.game-rules.keep-inventory",true);
        this.showDeathMessages = config.getBoolean("world.game-rules.show-death-messages",true);
        this.immediateRespawn = config.getBoolean("world.game-rules.immediate-respawn",false);

        this.soundWarning = config.getString("sounds.warning","block.note_block.pling");
        this.soundCountdown = config.getString("sounds.countdown","block.note_block.hat");
        this.soundSwapped = config.getString("sounds.swapped","entity.enderman.teleport");
        this.soundDeath = config.getString("sounds.death","entity.player.hurt");
        this.soundWinner = config.getString("sounds.winner","entity.player.levelup");

        this.pointsEnabled = config.getBoolean("points.enabled",true);
        this.pointsParticipation = config.getLong("points.participation",5L);
        this.pointsPerKill = config.getLong("points.per-kill",5L);
        this.pointsWinner = config.getLong("points.winner",20L);
        this.vipMultiplierEnabled = config.getBoolean("points.vip-multiplier",true);

        this.motdEnabled = config.getBoolean("motd.enabled",true);
        this.motdMachineLineEnabled = config.getBoolean("motd.machine-line-enabled",true);
        this.gameFinishedEnabled = config.getBoolean("integration.game-finished",true);
        this.playerLeaveGameEnabled = config.getBoolean("integration.player-leave-game",true);
        this.legacyPlayerLeaveWithoutMatchId = config.getBoolean("integration.player-leave-game-allow-missing-match-id",true);
        this.returnToLobbyEnabled = config.getBoolean("integration.return-to-lobby.enabled",true);
        this.returnToLobbyReason = config.getString("integration.return-to-lobby.reason","deathswap-finished");

        validate();
    }

    public static DeathSwapSettings load(Config config) {
        if (config == null) {
            throw new ConfigException("配置不能为空");
        }
        return new DeathSwapSettings(config);
    }

    private void validate() {
        require(minPlayers >= 2,"game.min-players 至少为 2");
        require(maxPlayers >= minPlayers,"game.max-players 不能小于 game.min-players");
        require(countdownSeconds >= 0,"game.countdown-seconds 不能小于 0");
        require(reconnectGraceSeconds >= 0,"game.reconnect-grace-seconds 不能小于 0");
        require(safeTimeSeconds >= 0,"swap.safe-time-seconds 不能小于 0");
        require(swapIntervalMinSeconds > 0,"swap.interval-min-seconds 必须大于 0");
        require(swapIntervalMaxSeconds >= swapIntervalMinSeconds,"swap.interval-max-seconds 不能小于最小值");
        require(swapWarningSeconds > 0,"swap.warning-seconds 必须大于 0");
        require(endingDelaySeconds >= 0,"lifecycle.ending-seconds 不能小于 0");
        require(resetDelaySeconds >= 0,"lifecycle.reset-seconds 不能小于 0");
        require(spawnRadius > 0,"arena.spawn-radius 必须大于 0");
        require(titleFadeInTicks >= 0 && titleStayTicks >= 0 && titleFadeOutTicks >= 0,"标题显示时间不能为负数");
        require(pointsParticipation >= 0L && pointsPerKill >= 0L && pointsWinner >= 0L,"积分不能为负数");
    }

    private static String required(String value,String key) {
        if (value == null || value.trim().isEmpty()) {
            throw new ConfigException(key + " 不能为空");
        }
        return value.trim();
    }

    private static String safeField(String value,String key) {
        String result = required(value,key);
        if (result.length() > 32 || result.indexOf('|') >= 0) {
            throw new ConfigException(key + " 长度不能超过 32 且不能包含竖线");
        }
        return result;
    }

    private static void require(boolean condition,String message) {
        if (!condition) {
            throw new ConfigException(message);
        }
    }

    public int getConfigVersion() { return configVersion; }
    public String getServerId() { return serverId; }
    public String getRoomId() { return roomId; }
    public String getMapId() { return mapId; }
    public int getMinPlayers() { return minPlayers; }
    public int getMaxPlayers() { return maxPlayers; }
    public int getCountdownSeconds() { return countdownSeconds; }
    public int getReconnectGraceSeconds() { return reconnectGraceSeconds; }
    public boolean isRequireMatchIdReconnect() { return requireMatchIdReconnect; }
    public int getSafeTimeSeconds() { return safeTimeSeconds; }
    public int getSwapIntervalMinSeconds() { return swapIntervalMinSeconds; }
    public int getSwapIntervalMaxSeconds() { return swapIntervalMaxSeconds; }
    public int getSwapWarningSeconds() { return swapWarningSeconds; }
    public int getTitleFadeInTicks() { return titleFadeInTicks; }
    public int getTitleStayTicks() { return titleStayTicks; }
    public int getTitleFadeOutTicks() { return titleFadeOutTicks; }
    public boolean isDenyDamageDuringSafeTime() { return denyDamageDuringSafeTime; }
    public int getEndingDelaySeconds() { return endingDelaySeconds; }
    public int getResetDelaySeconds() { return resetDelaySeconds; }
    public String getWorldName() { return worldName; }
    public double getCenterX() { return centerX; }
    public double getCenterY() { return centerY; }
    public double getCenterZ() { return centerZ; }
    public double getSpawnRadius() { return spawnRadius; }
    public boolean isFindSafeY() { return findSafeY; }
    public boolean isWaitingUseWorldSpawn() { return waitingUseWorldSpawn; }
    public double getWaitingX() { return waitingX; }
    public double getWaitingY() { return waitingY; }
    public double getWaitingZ() { return waitingZ; }
    public boolean isPvpDuringRunning() { return pvpDuringRunning; }
    public String getWaitingDifficulty() { return waitingDifficulty; }
    public String getRunningDifficulty() { return runningDifficulty; }
    public boolean isAdvanceTime() { return advanceTime; }
    public boolean isAdvanceWeather() { return advanceWeather; }
    public boolean isSpawnMobs() { return spawnMobs; }
    public boolean isEntityDrops() { return entityDrops; }
    public boolean isMobGriefing() { return mobGriefing; }
    public boolean isFallDamage() { return fallDamage; }
    public boolean isNaturalRegeneration() { return naturalRegeneration; }
    public boolean isKeepInventory() { return keepInventory; }
    public boolean isShowDeathMessages() { return showDeathMessages; }
    public boolean isImmediateRespawn() { return immediateRespawn; }
    public String getSoundWarning() { return soundWarning; }
    public String getSoundCountdown() { return soundCountdown; }
    public String getSoundSwapped() { return soundSwapped; }
    public String getSoundDeath() { return soundDeath; }
    public String getSoundWinner() { return soundWinner; }
    public boolean isPointsEnabled() { return pointsEnabled; }
    public long getPointsParticipation() { return pointsParticipation; }
    public long getPointsPerKill() { return pointsPerKill; }
    public long getPointsWinner() { return pointsWinner; }
    public boolean isVipMultiplierEnabled() { return vipMultiplierEnabled; }
    public boolean isMotdEnabled() { return motdEnabled; }
    public boolean isMotdMachineLineEnabled() { return motdMachineLineEnabled; }
    public boolean isGameFinishedEnabled() { return gameFinishedEnabled; }
    public boolean isPlayerLeaveGameEnabled() { return playerLeaveGameEnabled; }
    public boolean isLegacyPlayerLeaveWithoutMatchId() { return legacyPlayerLeaveWithoutMatchId; }
    public boolean isReturnToLobbyEnabled() { return returnToLobbyEnabled; }
    public String getReturnToLobbyReason() { return returnToLobbyReason; }
}