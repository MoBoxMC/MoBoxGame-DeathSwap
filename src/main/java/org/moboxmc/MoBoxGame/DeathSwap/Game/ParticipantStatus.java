package org.moboxmc.MoBoxGame.DeathSwap.Game;

/**
 * 玩家在当前房间中的状态。
 */
public enum ParticipantStatus {
    WAITING,
    ALIVE,
    RECONNECTING,
    ELIMINATED,
    WINNER
}