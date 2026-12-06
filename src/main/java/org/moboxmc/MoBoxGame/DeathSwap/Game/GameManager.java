package org.moboxmc.MoBoxGame.DeathSwap.Game;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.moboxmc.MoBoxGame.DeathSwap.Config.DeathSwapSettings;
import org.moboxmc.MoBoxGame.DeathSwap.Integration.LevelPointService;
import org.moboxmc.MoBoxGame.DeathSwap.Integration.ProxyBridge;
import org.moboxmc.MoBoxGame.DeathSwap.Integration.VipMultiplierService;
import org.moboxmc.MoBoxGame.DeathSwap.Motd.MotdService;
import org.moboxmc.MoBoxGame.DeathSwap.Player.PlayerSnapshot;
import org.moboxmc.MoBoxGame.DeathSwap.World.WorldController;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibScheduler;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.GameFinishedPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.MatchPlayerResult;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerLeaveGamePayload;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 单服务器单房间的死亡交换状态机。
 *
 * 所有公开生命周期方法都必须在 Spigot 主线程调用。
 */
public final class GameManager {
    private final MessageService messages;
    private final LibScheduler scheduler;
    private final LibLogger logger;
    private final WorldController world;
    private final MotdService motd;
    private final ProxyBridge proxy;
    private final LevelPointService levels;
    private final VipMultiplierService vip;
    private final Random random;
    private final Map<UUID,Participant> participants;
    private final Set<UUID> activeLeavingPlayers;
    private final Map<UUID,ProxyConnection> pendingProxyConnections;

    private volatile DeathSwapSettings settings;
    private GamePhase phase;
    private int countdownRemaining;
    private int safeRemaining;
    private long nextSwapAt;
    private int lastAnnouncedSecond;
    private boolean swapWarningSent;
    private int endingRemaining;
    private int resetRemaining;
    private volatile String matchId;
    private long matchStartedAt;
    private long matchEndedAt;
    private boolean outcomeCommitted;
    private boolean returnIssued;
    private MatchOutcome lastOutcome;
    private LibTask tickTask;
    private boolean shuttingDown;

    public GameManager(MessageService messages,LibScheduler scheduler,LibLogger logger,
                       WorldController world,MotdService motd,ProxyBridge proxy,
                       LevelPointService levels,VipMultiplierService vip,DeathSwapSettings settings) {
        this.messages = messages;
        this.scheduler = scheduler;
        this.logger = logger;
        this.world = world;
        this.motd = motd;
        this.proxy = proxy;
        this.levels = levels;
        this.vip = vip;
        this.settings = settings;
        this.random = new Random();
        this.participants = new LinkedHashMap<UUID,Participant>();
        this.activeLeavingPlayers = Collections.newSetFromMap(new ConcurrentHashMap<UUID,Boolean>());
        this.pendingProxyConnections = new ConcurrentHashMap<UUID,ProxyConnection>();
        this.phase = GamePhase.WAITING;
    }

    public void start() {
        phase = GamePhase.WAITING;
        matchId = MatchIdGenerator.next();
        world.applyWaitingRules();
        publishMotd();
        tickTask = scheduler.runSyncTimer(new Runnable() {
            @Override
            public void run() {
                tick();
            }
        },1000L,1000L);
        logger.info("死亡交换房间已启动，等待玩家加入");
        for (Player player : Bukkit.getOnlinePlayers()) {
            playerJoined(player);
        }
    }

    public void shutdown() {
        shuttingDown = true;
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        for (Participant participant : participants.values()) {
            Player player = Bukkit.getPlayer(participant.getUuid());
            if (player != null && player.isOnline()) {
                restoreParticipant(player,participant);
            }
        }
        world.restoreOriginal();
        motd.offline(matchId);
        participants.clear();
    }

    public void setSettings(DeathSwapSettings settings) {
        if (settings != null) {
            this.settings = settings;
        }
    }

    public boolean canReload() {
        return phase == GamePhase.WAITING;
    }

    public void reloadWaiting() {
        world.applyWaitingRules();
        publishMotd();
        broadcast("general.reload-success");
    }

    public GamePhase getPhase() {
        return phase;
    }

    public String getMatchId() {
        return matchId;
    }

    public int getParticipantCount() {
        return participants.size();
    }

    public int getOnlineParticipantCount() {
        int count = 0;
        for (Participant participant : participants.values()) {
            Player player = Bukkit.getPlayer(participant.getUuid());
            if (player != null && player.isOnline()) {
                count++;
            }
        }
        return count;
    }

    public int getSurvivorCount() {
        int count = 0;
        for (Participant participant : participants.values()) {
            if (participant.isSurvivor()) {
                count++;
            }
        }
        return count;
    }

    public int getCountdownRemaining() { return countdownRemaining; }
    public int getSafeRemaining() { return safeRemaining; }

    public long getNextSwapSeconds() {
        if (nextSwapAt <= 0L) {
            return -1L;
        }
        long remaining = nextSwapAt - System.currentTimeMillis();
        return remaining <= 0L ? 0L : (remaining + 999L) / 1000L;
    }

    public MatchOutcome getLastOutcome() { return lastOutcome; }

    /**
     * Proxy 在传送前发送 PLAYER_CONNECT 时记录比赛上下文。该方法可从消息线程调用。
     */
    public void registerProxyConnection(PlayerConnectPayload payload) {
        if (payload == null || payload.getPlayerUuid() == null || shuttingDown) {
            return;
        }
        if (payload.getGameId() != null && !"deathswap".equalsIgnoreCase(payload.getGameId())) {
            return;
        }
        if (payload.getRoomId() != null && !payload.getRoomId().isEmpty()
                && !settings.getRoomId().equalsIgnoreCase(payload.getRoomId())) {
            logger.warn("忽略房间不匹配的 PLAYER_CONNECT：" + payload.getRoomId());
            return;
        }
        String proxyMatchId = payload.getMatchId();
        if (proxyMatchId != null && !proxyMatchId.isEmpty() && !MatchIdGenerator.isValid(proxyMatchId)) {
            logger.warn("PLAYER_CONNECT 携带了非法 matchId：" + proxyMatchId);
            proxyMatchId = null;
        } else if (proxyMatchId != null) {
            proxyMatchId = proxyMatchId.trim();
        }
        pendingProxyConnections.put(payload.getPlayerUuid(),
                new ProxyConnection(proxyMatchId,payload.isReconnect(),System.currentTimeMillis()));
        logger.debug("记录 PLAYER_CONNECT 上下文：" + payload.getPlayerUuid() + " / " + proxyMatchId
                + " / reconnect=" + payload.isReconnect());
    }

    /**
     * 标记玩家由 Proxy 主动带离游戏。该方法可从消息线程调用，真正淘汰在主线程完成。
     */
    public void markActiveLeave(UUID playerId) {
        if (playerId != null) {
            activeLeavingPlayers.add(playerId);
        }
    }

    /**
     * MessageBus 异步收到 PLAYER_LEAVE_GAME 后立即留下主动离开标记，并切回主线程处理。
     */
    public void receivePlayerLeaveGame(final PlayerLeaveGamePayload payload) {
        if (!settings.isPlayerLeaveGameEnabled() || payload == null || payload.getPlayerUuid() == null) {
            return;
        }
        if (payload.getGameId() != null && !"deathswap".equalsIgnoreCase(payload.getGameId())) {
            return;
        }
        if (payload.getRoomId() != null && !payload.getRoomId().isEmpty()
                && !settings.getRoomId().equalsIgnoreCase(payload.getRoomId())) {
            logger.warn("忽略房间不匹配的 PLAYER_LEAVE_GAME：" + payload.getRoomId());
            return;
        }
        final UUID playerId = payload.getPlayerUuid();
        String parsedLeaveMatchId = payload.getMatchId();
        if (parsedLeaveMatchId != null) {
            parsedLeaveMatchId = parsedLeaveMatchId.trim();
            if (!parsedLeaveMatchId.isEmpty() && !MatchIdGenerator.isValid(parsedLeaveMatchId)) {
                logger.warn("PLAYER_LEAVE_GAME 携带了非法 matchId：" + parsedLeaveMatchId);
                return;
            }
        }
        final String leaveMatchId = parsedLeaveMatchId;
        if ((leaveMatchId == null || leaveMatchId.isEmpty())
                && !settings.isLegacyPlayerLeaveWithoutMatchId()) {
            logger.warn("PLAYER_LEAVE_GAME 缺少 matchId，兼容窗口已关闭，忽略该消息：" + playerId);
            return;
        }
        if (leaveMatchId != null && !leaveMatchId.isEmpty() && matchId != null
                && !leaveMatchId.equals(matchId)) {
            logger.info("忽略旧比赛 PLAYER_LEAVE_GAME 上下文：" + playerId + " / " + leaveMatchId);
            return;
        }
        final String reason = payload.getReason() == null ? "proxy" : payload.getReason();
        markActiveLeave(playerId);
        scheduler.runSync(new Runnable() {
            @Override
            public void run() {
                handlePlayerLeaveGame(playerId,leaveMatchId,reason);
            }
        });
    }

    /**
     * 处理 PLAYER_LEAVE_GAME。必须在主线程调用。
     */
    public void handlePlayerLeaveGame(UUID playerId,String leaveMatchId,String reason) {
        if (playerId == null) {
            return;
        }
        activeLeavingPlayers.remove(playerId);
        if (leaveMatchId != null && !leaveMatchId.isEmpty() && matchId != null
                && !leaveMatchId.equals(matchId)) {
            logger.info("忽略旧比赛 PLAYER_LEAVE_GAME：" + playerId + " / " + leaveMatchId
                    + "，当前 " + matchId);
            return;
        }
        Participant participant = participants.get(playerId);
        if (participant == null) {
            return;
        }
        Player player = Bukkit.getPlayer(playerId);
        applyActiveLeave(participant,player,reason);
    }

    public void playerJoined(Player player) {
        if (player == null || shuttingDown) {
            return;
        }
        ProxyConnection connection = consumeProxyConnection(player.getUniqueId());
        if (connection != null) {
            logger.debug("玩家 " + player.getName() + " 进入房间，Proxy matchId=" + connection.matchId
                    + " reconnect=" + connection.reconnect);
        }
        if (connection != null && connection.matchId != null && matchId != null
                && !connection.matchId.equals(matchId)) {
            rejectStaleConnection(player,connection.matchId);
            return;
        }
        Participant existing = participants.get(player.getUniqueId());
        if (existing != null) {
            if (phase == GamePhase.RUNNING && existing.getStatus() == ParticipantStatus.RECONNECTING) {
                if (canRestoreReconnect(existing)) {
                    reconnect(player,existing);
                } else {
                    rejectStaleReconnect(player,existing);
                }
                return;
            }
            if (phase == GamePhase.WAITING || phase == GamePhase.COUNTDOWN) {
                prepareWaitingPlayer(player);
                player.teleport(world.waitingSpawn());
                return;
            }
            rejectPlayer(player,"player.join-rejected");
            return;
        }
        if (phase != GamePhase.WAITING && phase != GamePhase.COUNTDOWN) {
            rejectPlayer(player,"player.join-rejected");
            return;
        }
        if (participants.size() >= settings.getMaxPlayers()) {
            rejectPlayer(player,"player.room-full");
            return;
        }
        Participant participant = new Participant(player.getUniqueId(),player.getName());
        participant.setOriginalSnapshot(PlayerSnapshot.capture(player));
        participant.setStatus(ParticipantStatus.WAITING);
        participant.setLastKnownLocation(world.waitingSpawn());
        participants.put(player.getUniqueId(),participant);
        prepareWaitingPlayer(player);
        player.teleport(world.waitingSpawn());
        send(player,"player.joined",participant.getName(),String.valueOf(participants.size()),String.valueOf(settings.getMaxPlayers()));
        broadcast("player.joined-broadcast",participant.getName(),String.valueOf(participants.size()),String.valueOf(settings.getMaxPlayers()));
        publishMotd();
        if (phase == GamePhase.WAITING && participants.size() >= settings.getMinPlayers()) {
            beginCountdown();
        }
    }
    public void playerQuit(Player player) {
        if (player == null) {
            return;
        }
        Participant participant = participants.get(player.getUniqueId());
        if (activeLeavingPlayers.remove(player.getUniqueId())) {
            if (participant != null) {
                applyActiveLeave(participant,player,"proxy-active-leave");
            }
            return;
        }
        if (participant == null) {
            return;
        }
        if (phase == GamePhase.WAITING || phase == GamePhase.COUNTDOWN) {
            participants.remove(player.getUniqueId());
            participant.clearReconnectState();
            broadcast("player.left",participant.getName(),String.valueOf(participants.size()));
            if (phase == GamePhase.COUNTDOWN && participants.size() < settings.getMinPlayers()) {
                cancelCountdown();
            }
            publishMotd();
            return;
        }
        if (phase == GamePhase.RUNNING && participant.getStatus() == ParticipantStatus.ALIVE) {
            participant.setStatus(ParticipantStatus.RECONNECTING);
            participant.setDisconnectedAt(System.currentTimeMillis());
            participant.setDisconnectedMatchId(matchId);
            participant.setLastKnownLocation(player.getLocation());
            participant.setReconnectSnapshot(PlayerSnapshot.capture(player));
            broadcast("player.disconnected",participant.getName(),String.valueOf(settings.getReconnectGraceSeconds()));
            publishMotd();
        }
    }

    public void playerDied(Player player) {
        Participant participant = participants.get(player.getUniqueId());
        if (participant == null || participant.getStatus() != ParticipantStatus.ALIVE) {
            return;
        }
        Player killer = player.getKiller();
        if (killer != null && !killer.getUniqueId().equals(player.getUniqueId())) {
            Participant killerParticipant = participants.get(killer.getUniqueId());
            if (killerParticipant != null && killerParticipant.getStatus() == ParticipantStatus.ALIVE) {
                killerParticipant.incrementKills();
            }
        }
        eliminate(participant,"death",killer == null ? "" : killer.getName());
        playSound(player,settings.getSoundDeath(),1.0F,0.7F);
        evaluateLater();
    }

    public void playerRespawn(Player player) {
        Participant participant = participants.get(player.getUniqueId());
        if (participant == null) {
            return;
        }
        if (participant.getStatus() == ParticipantStatus.ELIMINATED
                && (phase == GamePhase.RUNNING || phase == GamePhase.ENDING)) {
            final Player target = player;
            scheduler.runSync(new Runnable() {
                @Override
                public void run() {
                    if (target.isOnline()) {
                        target.setGameMode(GameMode.SPECTATOR);
                        target.teleport(world.waitingSpawn());
                    }
                }
            });
        }
    }

    public boolean shouldCancelDamage(Player victim,Player attacker) {
        Participant target = participants.get(victim.getUniqueId());
        if (target == null) {
            return true;
        }
        if (phase != GamePhase.RUNNING || target.getStatus() != ParticipantStatus.ALIVE) {
            return true;
        }
        if (safeRemaining > 0 && settings.isDenyDamageDuringSafeTime()) {
            return true;
        }
        if (attacker != null) {
            Participant source = participants.get(attacker.getUniqueId());
            if (source == null || source.getStatus() != ParticipantStatus.ALIVE) {
                return true;
            }
            if (!settings.isPvpDuringRunning() || safeRemaining > 0) {
                return true;
            }
        }
        return false;
    }

    public boolean forceStart() {
        if (phase != GamePhase.WAITING && phase != GamePhase.COUNTDOWN) {
            return false;
        }
        if (countWaitingPlayers() < 2) {
            return false;
        }
        startMatch(true);
        return true;
    }

    public boolean stopMatch() {
        if (phase == GamePhase.COUNTDOWN) {
            cancelCountdown();
            return true;
        }
        if (phase == GamePhase.RUNNING) {
            finishMatch("ADMIN_STOP",null);
            return true;
        }
        return false;
    }

    public boolean forceSwap() {
        if (phase != GamePhase.RUNNING) {
            return false;
        }
        safeRemaining = 0;
        world.enablePvp();
        performSwap(true);
        beginNextSwapTimer(System.currentTimeMillis());
        return true;
    }

    public boolean forceFinish(String winnerName) {
        if (phase != GamePhase.RUNNING) {
            return false;
        }
        Participant winner = findParticipant(winnerName);
        if (winner == null || !winner.isSurvivor()) {
            return false;
        }
        winner.setStatus(ParticipantStatus.WINNER);
        finishMatch("ADMIN_WINNER:" + winner.getUuid(),winner);
        return true;
    }

    public boolean requestLeave(Player player) {
        Participant participant = participants.get(player.getUniqueId());
        if (participant == null) {
            return false;
        }
        if (phase == GamePhase.WAITING || phase == GamePhase.COUNTDOWN) {
            participants.remove(player.getUniqueId());
            participant.clearReconnectState();
            restoreParticipant(player,participant);
            broadcast("player.left",participant.getName(),String.valueOf(participants.size()));
            if (phase == GamePhase.COUNTDOWN && participants.size() < settings.getMinPlayers()) {
                cancelCountdown();
            }
            activeLeavingPlayers.add(player.getUniqueId());
            returnToLobby(player,settings.getReturnToLobbyReason());
            publishMotd();
            return true;
        }
        if (phase == GamePhase.RUNNING && (participant.getStatus() == ParticipantStatus.ALIVE
                || participant.getStatus() == ParticipantStatus.RECONNECTING)) {
            activeLeavingPlayers.add(player.getUniqueId());
            applyActiveLeave(participant,player,"command-leave");
            returnToLobby(player,settings.getReturnToLobbyReason());
            return true;
        }
        return false;
    }

    public Participant findParticipant(String name) {
        if (name == null) {
            return null;
        }
        for (Participant participant : participants.values()) {
            if (participant.getName().equalsIgnoreCase(name)) {
                return participant;
            }
        }
        return null;
    }

    public List<String> debugLines() {
        List<String> lines = new ArrayList<String>();
        lines.add("phase=" + phase.name());
        lines.add("match=" + (matchId == null ? "-" : matchId));
        lines.add("participants=" + participants.size() + " survivors=" + getSurvivorCount()
                + " online=" + getOnlineParticipantCount());
        lines.add("countdown=" + countdownRemaining + " safe=" + safeRemaining
                + " nextSwap=" + getNextSwapSeconds());
        lines.add("ending=" + endingRemaining + " reset=" + resetRemaining);
        lines.add("level=" + levels.isAvailable() + " vip=" + vip.isAvailable());
        for (Participant participant : participants.values()) {
            lines.add(participant.getName() + " status=" + participant.getStatus().name()
                    + " kills=" + participant.getKills() + " points=" + participant.getRewardPoints());
        }
        return lines;
    }

    public List<String> statusLines() {
        List<String> lines = new ArrayList<String>();
        lines.add("phase=" + phase.name());
        lines.add("players=" + participants.size() + "/" + settings.getMaxPlayers()
                + " survivors=" + getSurvivorCount());
        if (phase == GamePhase.COUNTDOWN) {
            lines.add("countdown=" + countdownRemaining);
        }
        if (phase == GamePhase.RUNNING) {
            lines.add("safe=" + safeRemaining);
            lines.add("nextSwap=" + getNextSwapSeconds());
        }
        if (lastOutcome != null) {
            lines.add("lastResult=" + lastOutcome.getResult());
        }
        return lines;
    }
    private void tick() {
        if (shuttingDown) {
            return;
        }
        try {
            prunePendingConnections();
            if (phase == GamePhase.COUNTDOWN) {
                tickCountdown();
            } else if (phase == GamePhase.RUNNING) {
                tickRunning();
            } else if (phase == GamePhase.ENDING) {
                tickEnding();
            } else if (phase == GamePhase.RESETTING) {
                tickResetting();
            }
            publishMotd();
        } catch (Exception exception) {
            logger.error("死亡交换主循环异常",exception);
        }
    }

    private void tickCountdown() {
        countdownRemaining--;
        if (countdownRemaining <= 0) {
            startMatch(false);
            return;
        }
        broadcast("countdown.chat",String.valueOf(countdownRemaining));
        for (Player player : onlineWaitingPlayers()) {
            playSound(player,settings.getSoundCountdown(),0.7F,1.0F);
        }
    }

    private void tickRunning() {
        long now = System.currentTimeMillis();
        expireDisconnected(now);
        if (phase != GamePhase.RUNNING) {
            return;
        }
        evaluateOutcome();
        if (phase != GamePhase.RUNNING) {
            return;
        }
        if (safeRemaining > 0) {
            safeRemaining--;
            if (safeRemaining == 0) {
                broadcast("game.safe-time-ended");
                world.enablePvp();
                beginNextSwapTimer(now);
            }
            return;
        }
        if (nextSwapAt <= 0L) {
            beginNextSwapTimer(now);
            return;
        }
        long remaining = nextSwapAt - now;
        if (remaining <= 0L) {
            performSwap(false);
            beginNextSwapTimer(now);
            return;
        }
        int seconds = (int)((remaining + 999L) / 1000L);
        if (seconds <= settings.getSwapWarningSeconds() && seconds != lastAnnouncedSecond) {
            lastAnnouncedSecond = seconds;
            if (!swapWarningSent) {
                swapWarningSent = true;
                broadcast("swap.warning",String.valueOf(seconds));
                for (Player player : onlineAlivePlayers()) {
                    player.sendTitle(messages.get("swap.warning-title"),
                            messages.get("swap.warning-subtitle",String.valueOf(seconds)),
                            settings.getTitleFadeInTicks(),settings.getTitleStayTicks(),settings.getTitleFadeOutTicks());
                    playSound(player,settings.getSoundWarning(),1.0F,1.2F);
                }
            } else {
                broadcast("swap.countdown",String.valueOf(seconds));
                for (Player player : onlineAlivePlayers()) {
                    playSound(player,settings.getSoundCountdown(),0.8F,1.4F);
                }
            }
        }
    }

    private void tickEnding() {
        endingRemaining--;
        if (endingRemaining <= 0) {
            finishCleanup();
        }
    }

    private void tickResetting() {
        resetRemaining--;
        if (resetRemaining <= 0) {
            resetToWaiting();
        }
    }

    private void beginCountdown() {
        phase = GamePhase.COUNTDOWN;
        countdownRemaining = settings.getCountdownSeconds();
        broadcast("countdown.started",String.valueOf(countdownRemaining));
        publishMotd();
        if (countdownRemaining <= 0) {
            startMatch(false);
        }
    }

    private void cancelCountdown() {
        if (phase != GamePhase.COUNTDOWN) {
            return;
        }
        phase = GamePhase.WAITING;
        countdownRemaining = 0;
        broadcast("countdown.cancelled");
        publishMotd();
    }

    private void startMatch(boolean forced) {
        if (phase == GamePhase.RUNNING || phase == GamePhase.ENDING || phase == GamePhase.RESETTING) {
            return;
        }
        List<Participant> waiting = new ArrayList<Participant>();
        for (Participant participant : participants.values()) {
            if (participant.getStatus() == ParticipantStatus.WAITING) {
                waiting.add(participant);
            }
        }
        if (waiting.size() < 2) {
            cancelCountdown();
            broadcast("game.not-enough-players");
            return;
        }
        phase = GamePhase.RUNNING;
        if (!MatchIdGenerator.isValid(matchId)) {
            matchId = MatchIdGenerator.next();
        }
        matchStartedAt = System.currentTimeMillis();
        matchEndedAt = 0L;
        outcomeCommitted = false;
        returnIssued = false;
        lastOutcome = null;
        countdownRemaining = 0;
        safeRemaining = settings.getSafeTimeSeconds();
        nextSwapAt = 0L;
        lastAnnouncedSecond = -1;
        swapWarningSent = false;
        endingRemaining = 0;
        resetRemaining = 0;
        world.applyRunningRules();
        if (safeRemaining <= 0) {
            world.enablePvp();
        }

        List<Location> spawns = world.createStartSpawns(waiting.size());
        for (int i = 0; i < waiting.size(); i++) {
            Participant participant = waiting.get(i);
            participant.setStatus(ParticipantStatus.ALIVE);
            participant.setDisconnectedAt(0L);
            participant.setLastKnownLocation(spawns.get(i));
            Player player = Bukkit.getPlayer(participant.getUuid());
            if (player != null && player.isOnline()) {
                resetForGame(player);
                player.teleport(spawns.get(i));
                player.sendTitle(messages.get("game.start-title"),messages.get("game.start-subtitle"),
                        settings.getTitleFadeInTicks(),settings.getTitleStayTicks(),settings.getTitleFadeOutTicks());
                playSound(player,settings.getSoundWarning(),1.0F,1.0F);
            }
        }
        broadcast("game.started",String.valueOf(waiting.size()),forced ? "管理员" : "人数满足");
        if (safeRemaining > 0) {
            broadcast("game.safe-time",String.valueOf(safeRemaining));
            world.disablePvp();
        } else {
            beginNextSwapTimer(System.currentTimeMillis());
        }
        publishMotd();
    }

    private void beginNextSwapTimer(long now) {
        int min = settings.getSwapIntervalMinSeconds();
        int max = settings.getSwapIntervalMaxSeconds();
        int seconds = min + (max > min ? random.nextInt(max - min + 1) : 0);
        nextSwapAt = now + seconds * 1000L;
        lastAnnouncedSecond = -1;
        swapWarningSent = false;
    }

    private void performSwap(boolean forced) {
        List<UUID> alive = new ArrayList<UUID>();
        for (Participant participant : participants.values()) {
            if (participant.getStatus() != ParticipantStatus.ALIVE) {
                continue;
            }
            Player player = Bukkit.getPlayer(participant.getUuid());
            if (player != null && player.isOnline() && player.getWorld().equals(world.getWorld())) {
                alive.add(participant.getUuid());
            }
        }
        if (alive.size() < 2) {
            broadcast("swap.not-enough-players");
            return;
        }
        Map<UUID,Location> locations = new HashMap<UUID,Location>();
        for (UUID uuid : alive) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                locations.put(uuid,player.getLocation().clone());
            }
        }
        List<SwapPair> pairs = SwapPlanner.plan(alive,random);
        for (SwapPair pair : pairs) {
            Player first = Bukkit.getPlayer(pair.getFirst());
            Player second = Bukkit.getPlayer(pair.getSecond());
            Location firstLocation = locations.get(pair.getFirst());
            Location secondLocation = locations.get(pair.getSecond());
            if (first == null || second == null || firstLocation == null || secondLocation == null) {
                continue;
            }
            if (!first.teleport(secondLocation) || !second.teleport(firstLocation)) {
                logger.warn("玩家 " + first.getName() + " 与 " + second.getName() + " 交换传送失败");
            }
            Participant firstParticipant = participants.get(first.getUniqueId());
            Participant secondParticipant = participants.get(second.getUniqueId());
            if (firstParticipant != null) {
                firstParticipant.setLastKnownLocation(secondLocation);
            }
            if (secondParticipant != null) {
                secondParticipant.setLastKnownLocation(firstLocation);
            }
        }
        for (UUID uuid : alive) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.sendTitle(messages.get("swap.done-title"),messages.get("swap.done-subtitle"),
                        settings.getTitleFadeInTicks(),settings.getTitleStayTicks(),settings.getTitleFadeOutTicks());
                playSound(player,settings.getSoundSwapped(),1.0F,0.8F);
            }
        }
        broadcast(forced ? "swap.admin-forced" : "swap.done",String.valueOf(pairs.size()));
        if (alive.size() % 2 != 0) {
            broadcast("swap.odd-player");
        }
    }
    private void expireDisconnected(long now) {
        long graceMillis = Math.max(0L,settings.getReconnectGraceSeconds() * 1000L);
        List<Participant> expired = new ArrayList<Participant>();
        for (Participant participant : participants.values()) {
            if (participant.getStatus() != ParticipantStatus.RECONNECTING) {
                continue;
            }
            if (now - participant.getDisconnectedAt() >= graceMillis) {
                expired.add(participant);
            }
        }
        for (Participant participant : expired) {
            participant.clearReconnectState();
            participant.setStatus(ParticipantStatus.ELIMINATED);
            broadcast("player.reconnect-timeout",participant.getName());
        }
    }

    private void reconnect(Player player,Participant participant) {
        PlayerSnapshot reconnectSnapshot = participant.getReconnectSnapshot();
        if (reconnectSnapshot != null) {
            reconnectSnapshot.restore(player);
        }
        participant.setStatus(ParticipantStatus.ALIVE);
        Location location = participant.getLastKnownLocation();
        participant.clearReconnectState();
        player.setGameMode(GameMode.SURVIVAL);
        player.setInvulnerable(false);
        player.teleport(location == null ? world.waitingSpawn() : location);
        send(player,"player.reconnected",String.valueOf(settings.getReconnectGraceSeconds()));
        send(player,"player.reconnect-restored");
        broadcast("player.reconnected-broadcast",participant.getName());
        playSound(player,settings.getSoundSwapped(),0.8F,1.2F);
        publishMotd();
    }

    private boolean canRestoreReconnect(Participant participant) {
        if (phase != GamePhase.RUNNING || participant.getStatus() != ParticipantStatus.RECONNECTING) {
            return false;
        }
        return ReconnectPolicy.canRestore(settings.isRequireMatchIdReconnect(),matchId,
                participant.getDisconnectedMatchId(),participant.getDisconnectedAt(),
                System.currentTimeMillis(),settings.getReconnectGraceSeconds());
    }

    private void rejectStaleReconnect(Player player,Participant participant) {
        participant.clearReconnectState();
        participant.setStatus(ParticipantStatus.ELIMINATED);
        send(player,"player.reconnect-match-mismatch");
        logger.warn("玩家 " + player.getName() + " 的重连 matchId 与当前房间不一致，拒绝恢复旧比赛");
        if (phase == GamePhase.RUNNING) {
            broadcast("player.reconnect-match-mismatch-broadcast",participant.getName());
            player.setGameMode(GameMode.SPECTATOR);
            player.teleport(world.waitingSpawn());
            evaluateOutcome();
        } else {
            player.setGameMode(GameMode.SPECTATOR);
            player.teleport(world.waitingSpawn());
            if (settings.isReturnToLobbyEnabled()) {
                returnToLobby(player,settings.getReturnToLobbyReason());
            }
        }
        publishMotd();
    }

    private void rejectStaleConnection(Player player,String proxyMatchId) {
        Participant participant = participants.get(player.getUniqueId());
        if (participant != null) {
            participant.clearReconnectState();
            participant.setStatus(ParticipantStatus.ELIMINATED);
        }
        send(player,"player.reconnect-match-mismatch");
        logger.warn("玩家 " + player.getName() + " 的 Proxy matchId " + proxyMatchId
                + " 与当前房间 " + matchId + " 不一致，拒绝恢复比赛");
        player.setGameMode(GameMode.SPECTATOR);
        player.teleport(world.waitingSpawn());
        if (settings.isReturnToLobbyEnabled()) {
            returnToLobby(player,settings.getReturnToLobbyReason());
        }
        if (phase == GamePhase.RUNNING) {
            evaluateOutcome();
        }
        publishMotd();
    }

    private void applyActiveLeave(Participant participant,Player player,String reason) {
        participant.clearReconnectState();
        if (phase == GamePhase.WAITING || phase == GamePhase.COUNTDOWN) {
            participants.remove(participant.getUuid());
            if (player != null && player.isOnline()) {
                restoreParticipant(player,participant);
            }
            broadcast("player.left",participant.getName(),String.valueOf(participants.size()));
            if (phase == GamePhase.COUNTDOWN && participants.size() < settings.getMinPlayers()) {
                cancelCountdown();
            }
            publishMotd();
            return;
        }
        if (phase == GamePhase.RUNNING && (participant.getStatus() == ParticipantStatus.ALIVE
                || participant.getStatus() == ParticipantStatus.RECONNECTING)) {
            participant.setStatus(ParticipantStatus.ELIMINATED);
            broadcast("player.active-leave",participant.getName());
            if (player != null && player.isOnline()) {
                restoreParticipant(player,participant);
            }
            logger.info("玩家 " + participant.getName() + " 主动离开游戏，原因 " + reason);
            publishMotd();
            evaluateOutcome();
            return;
        }
        if (phase == GamePhase.ENDING || phase == GamePhase.RESETTING) {
            participant.setStatus(ParticipantStatus.ELIMINATED);
            if (player != null && player.isOnline() && !returnIssued) {
                restoreParticipant(player,participant);
            }
            logger.info("玩家 " + participant.getName() + " 在结算阶段主动离开游戏，原因 " + reason);
        }
    }

    private void prunePendingConnections() {
        long threshold = System.currentTimeMillis() - 60000L;
        Iterator<Map.Entry<UUID,ProxyConnection>> iterator = pendingProxyConnections.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID,ProxyConnection> entry = iterator.next();
            if (entry.getValue().receivedAt < threshold) {
                iterator.remove();
            }
        }
    }
    private ProxyConnection consumeProxyConnection(UUID playerId) {
        ProxyConnection connection = pendingProxyConnections.remove(playerId);
        if (connection == null) {
            return null;
        }
        if (System.currentTimeMillis() - connection.receivedAt > 60000L) {
            return null;
        }
        return connection;
    }

    private void eliminate(Participant participant,String reason,String killerName) {
        participant.clearReconnectState();
        participant.setStatus(ParticipantStatus.ELIMINATED);
        broadcast("player.eliminated",participant.getName(),killerName == null || killerName.isEmpty() ? "环境" : killerName);
        logger.info("玩家 " + participant.getName() + " 被淘汰，原因 " + reason);
    }

    private void evaluateLater() {
        scheduler.runSync(new Runnable() {
            @Override
            public void run() {
                if (phase == GamePhase.RUNNING) {
                    evaluateOutcome();
                }
            }
        });
    }

    private void evaluateOutcome() {
        List<Participant> survivors = new ArrayList<Participant>();
        for (Participant participant : participants.values()) {
            if (participant.isSurvivor()) {
                survivors.add(participant);
            }
        }
        if (survivors.size() > 1) {
            return;
        }
        if (survivors.size() == 1) {
            Participant winner = survivors.get(0);
            winner.setStatus(ParticipantStatus.WINNER);
            finishMatch("WINNER:" + winner.getUuid(),winner);
        } else {
            finishMatch("NO_WINNER",null);
        }
    }

    private void finishMatch(String result,Participant winner) {
        if (phase != GamePhase.RUNNING) {
            return;
        }
        phase = GamePhase.ENDING;
        endingRemaining = Math.max(0,settings.getEndingDelaySeconds());
        matchEndedAt = System.currentTimeMillis();
        world.disablePvp();
        for (Participant participant : participants.values()) {
            if (participant.getStatus() == ParticipantStatus.ALIVE) {
                participant.setStatus(ParticipantStatus.ELIMINATED);
            }
        }
        if (winner != null) {
            winner.setStatus(ParticipantStatus.WINNER);
        }
        lastOutcome = new MatchOutcome(matchId,result,winner == null ? null : winner.getName(),matchStartedAt,matchEndedAt);
        if (winner != null) {
            broadcast("game.winner",winner.getName());
        } else {
            broadcast("game.no-winner");
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            playSound(player,settings.getSoundWinner(),1.0F,1.0F);
            if (winner != null) {
                player.sendTitle(messages.get("game.winner-title",winner.getName()),
                        messages.get("game.winner-subtitle"),settings.getTitleFadeInTicks(),
                        settings.getTitleStayTicks(),settings.getTitleFadeOutTicks());
            } else {
                player.sendTitle(messages.get("game.no-winner-title"),
                        messages.get("game.no-winner-subtitle"),settings.getTitleFadeInTicks(),
                        settings.getTitleStayTicks(),settings.getTitleFadeOutTicks());
            }
        }
        settleMatch(winner);
        publishMotd();
        if (endingRemaining <= 0) {
            finishCleanup();
        }
    }

    private void settleMatch(Participant winner) {
        if (outcomeCommitted) {
            return;
        }
        outcomeCommitted = true;
        GameFinishedPayload payload = new GameFinishedPayload();
        payload.setMatchId(matchId);
        payload.setGameId("deathswap");
        payload.setRoomId(settings.getRoomId());
        payload.setMapId(settings.getMapId());
        payload.setStartedAt(matchStartedAt);
        payload.setEndedAt(matchEndedAt);
        payload.setResult(lastOutcome == null ? "NO_WINNER" : lastOutcome.getResult());

        UUID sender = null;
        for (Participant participant : participants.values()) {
            long base = settings.isPointsEnabled()
                    ? PointCalculator.base(settings.getPointsParticipation(),settings.getPointsPerKill(),
                    settings.getPointsWinner(),participant.getKills(),participant == winner)
                    : 0L;
            long reward = vip.apply(participant.getUuid(),base,
                    settings.isPointsEnabled() && settings.isVipMultiplierEnabled());
            participant.setRewardPoints(reward);

            MatchPlayerResult result = new MatchPlayerResult();
            result.setPlayerUuid(participant.getUuid());
            result.setUsername(participant.getName());
            result.setTeam("");
            result.setScore(participant.getKills());
            result.setResult(participant.getStatus().name());
            result.setRewardPoints(reward);
            payload.getPlayers().add(result);

            if (levels.isAvailable() && reward > 0L) {
                levels.award(participant,reward,matchId);
                Player online = Bukkit.getPlayer(participant.getUuid());
                if (online != null && online.isOnline()) {
                    send(online,"points.reward",String.valueOf(reward),String.valueOf(participant.getKills()));
                }
            }
            if (sender == null) {
                Player online = Bukkit.getPlayer(participant.getUuid());
                if (online != null && online.isOnline()) {
                    sender = online.getUniqueId();
                }
            }
        }
        if (settings.isGameFinishedEnabled()) {
            if (sender == null) {
                logger.warn("本局没有在线玩家，无法通过玩家通道发送 GameFinished 消息");
            } else if (!proxy.sendGameFinished(payload,sender)) {
                logger.warn("GameFinished 消息发送失败，比赛 " + matchId);
            }
        }
    }
    private void finishCleanup() {
        if (returnIssued) {
            return;
        }
        returnIssued = true;
        phase = GamePhase.RESETTING;
        resetRemaining = Math.max(0,settings.getResetDelaySeconds());
        for (Participant participant : participants.values()) {
            Player player = Bukkit.getPlayer(participant.getUuid());
            if (player == null || !player.isOnline()) {
                continue;
            }
            restoreParticipant(player,participant);
            player.resetTitle();
            send(player,"game.returning");
            returnToLobby(player,settings.getReturnToLobbyReason());
        }
        publishMotd();
        if (resetRemaining <= 0) {
            resetToWaiting();
        }
    }

    private void resetToWaiting() {
        List<Player> stillOnline = new ArrayList<Player>();
        for (Participant participant : participants.values()) {
            Player player = Bukkit.getPlayer(participant.getUuid());
            if (player != null && player.isOnline()) {
                stillOnline.add(player);
            }
        }
        participants.clear();
        activeLeavingPlayers.clear();
        pendingProxyConnections.clear();
        matchId = MatchIdGenerator.next();
        matchStartedAt = 0L;
        matchEndedAt = 0L;
        countdownRemaining = 0;
        safeRemaining = 0;
        nextSwapAt = 0L;
        endingRemaining = 0;
        resetRemaining = 0;
        outcomeCommitted = false;
        returnIssued = false;
        phase = GamePhase.WAITING;
        world.applyWaitingRules();
        for (Player player : stillOnline) {
            playerJoined(player);
        }
        publishMotd();
        logger.info("死亡交换房间已重置为等待状态");
    }

    private int countWaitingPlayers() {
        int count = 0;
        for (Participant participant : participants.values()) {
            if (participant.getStatus() == ParticipantStatus.WAITING && Bukkit.getPlayer(participant.getUuid()) != null) {
                count++;
            }
        }
        return count;
    }

    private List<Player> onlineWaitingPlayers() {
        List<Player> result = new ArrayList<Player>();
        for (Participant participant : participants.values()) {
            if (participant.getStatus() != ParticipantStatus.WAITING) {
                continue;
            }
            Player player = Bukkit.getPlayer(participant.getUuid());
            if (player != null && player.isOnline()) {
                result.add(player);
            }
        }
        return result;
    }

    private List<Player> onlineAlivePlayers() {
        List<Player> result = new ArrayList<Player>();
        for (Participant participant : participants.values()) {
            if (participant.getStatus() != ParticipantStatus.ALIVE) {
                continue;
            }
            Player player = Bukkit.getPlayer(participant.getUuid());
            if (player != null && player.isOnline()) {
                result.add(player);
            }
        }
        return result;
    }

    public boolean isParticipant(Player player) {
        return player != null && participants.containsKey(player.getUniqueId());
    }

    public boolean shouldCancelFood(Player player) {
        if (player == null || !participants.containsKey(player.getUniqueId())) {
            return true;
        }
        return phase != GamePhase.RUNNING;
    }
    private void prepareWaitingPlayer(Player player) {
        player.setGameMode(GameMode.ADVENTURE);
        player.setInvulnerable(true);
        player.setAllowFlight(false);
        player.setFlying(false);
        player.setFireTicks(0);
        player.setFallDistance(0.0F);
        player.setFoodLevel(20);
        player.setHealth(player.getMaxHealth());
        clearInventory(player);
    }

    private void resetForGame(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.setInvulnerable(false);
        player.setAllowFlight(false);
        player.setFlying(false);
        player.setFireTicks(0);
        player.setFallDistance(0.0F);
        player.setFoodLevel(20);
        player.setSaturation(5.0F);
        player.setHealth(player.getMaxHealth());
        clearInventory(player);
    }

    private void clearInventory(Player player) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
        player.getInventory().setExtraContents(new ItemStack[1]);
    }

    private void restoreParticipant(Player player,Participant participant) {
        PlayerSnapshot snapshot = participant.getOriginalSnapshot();
        if (snapshot != null) {
            snapshot.restore(player);
        }
    }

    private void rejectPlayer(Player player,String key) {
        send(player,key);
        player.setGameMode(GameMode.SPECTATOR);
        player.teleport(world.waitingSpawn());
        if (settings.isReturnToLobbyEnabled()) {
            returnToLobby(player,settings.getReturnToLobbyReason());
        }
    }

    private void returnToLobby(Player player,String reason) {
        if (!settings.isReturnToLobbyEnabled() || player == null || !player.isOnline()) {
            return;
        }
        if (!proxy.returnToLobby(player.getUniqueId(),reason)) {
            logger.warn("玩家 " + player.getName() + " 返回大厅消息发送失败");
        }
    }

    private void publishMotd() {
        motd.update(phase,matchId,Bukkit.getOnlinePlayers().size());
    }

    private void broadcast(String key,Object... args) {
        Bukkit.broadcastMessage(messages.getWithPrefix(key,args));
    }

    private void send(Player player,String key,Object... args) {
        if (player != null && player.isOnline()) {
            player.sendMessage(messages.getWithPrefix(key,args));
        }
    }

    private void playSound(Player player,String sound,float volume,float pitch) {
        if (player == null || sound == null || sound.trim().isEmpty()) {
            return;
        }
        try {
            player.playSound(player.getLocation(),sound,volume,pitch);
        } catch (RuntimeException e) {
            logger.warn("播放音效 " + sound + " 失败：" + e.getMessage());
        }
    }

    private static final class ProxyConnection {
        private final String matchId;
        private final boolean reconnect;
        private final long receivedAt;

        private ProxyConnection(String matchId,boolean reconnect,long receivedAt) {
            this.matchId = matchId;
            this.reconnect = reconnect;
            this.receivedAt = receivedAt;
        }
    }
}