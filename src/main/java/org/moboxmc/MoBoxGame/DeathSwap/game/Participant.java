package org.moboxmc.MoBoxGame.DeathSwap.game;

import org.bukkit.Location;
import org.moboxmc.MoBoxGame.DeathSwap.player.PlayerSnapshot;

import java.util.UUID;

/**
 * 一名参赛玩家的房间状态。
 */
public final class Participant {
    private final UUID uuid;
    private final String name;
    private ParticipantStatus status;
    private PlayerSnapshot originalSnapshot;
    private PlayerSnapshot reconnectSnapshot;
    private String disconnectedMatchId;
    private Location lastKnownLocation;
    private long disconnectedAt;
    private int kills;
    private long rewardPoints;

    public Participant(UUID uuid,String name) {
        if (uuid == null || name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("玩家信息不能为空");
        }
        this.uuid = uuid;
        this.name = name;
        this.status = ParticipantStatus.WAITING;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public ParticipantStatus getStatus() {
        return status;
    }

    public void setStatus(ParticipantStatus status) {
        this.status = status == null ? ParticipantStatus.WAITING : status;
    }

    public boolean isSurvivor() {
        return status == ParticipantStatus.ALIVE
                || status == ParticipantStatus.RECONNECTING
                || status == ParticipantStatus.WINNER;
    }

    public boolean isAliveNow() {
        return status == ParticipantStatus.ALIVE || status == ParticipantStatus.WINNER;
    }

    public PlayerSnapshot getOriginalSnapshot() {
        return originalSnapshot;
    }

    public void setOriginalSnapshot(PlayerSnapshot originalSnapshot) {
        this.originalSnapshot = originalSnapshot;
    }

    public PlayerSnapshot getReconnectSnapshot() {
        return reconnectSnapshot;
    }

    public void setReconnectSnapshot(PlayerSnapshot reconnectSnapshot) {
        this.reconnectSnapshot = reconnectSnapshot;
    }

    public String getDisconnectedMatchId() {
        return disconnectedMatchId;
    }

    public void setDisconnectedMatchId(String disconnectedMatchId) {
        this.disconnectedMatchId = disconnectedMatchId;
    }

    public Location getLastKnownLocation() {
        return lastKnownLocation == null ? null : lastKnownLocation.clone();
    }

    public void setLastKnownLocation(Location lastKnownLocation) {
        this.lastKnownLocation = lastKnownLocation == null ? null : lastKnownLocation.clone();
    }

    public long getDisconnectedAt() {
        return disconnectedAt;
    }

    public void setDisconnectedAt(long disconnectedAt) {
        this.disconnectedAt = disconnectedAt;
    }

    public void clearReconnectState() {
        this.reconnectSnapshot = null;
        this.disconnectedMatchId = null;
        this.disconnectedAt = 0L;
    }

    public int getKills() {
        return kills;
    }

    public void incrementKills() {
        this.kills++;
    }

    public long getRewardPoints() {
        return rewardPoints;
    }

    public void setRewardPoints(long rewardPoints) {
        this.rewardPoints = rewardPoints;
    }
}