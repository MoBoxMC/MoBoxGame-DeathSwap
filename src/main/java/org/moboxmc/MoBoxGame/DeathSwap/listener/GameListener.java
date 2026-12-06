package org.moboxmc.MoBoxGame.DeathSwap.listener;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.moboxmc.MoBoxGame.DeathSwap.game.GameManager;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

/**
 * Spigot 玩家生命周期与伤害监听器。
 */
public final class GameListener implements Listener {
    private final GameManager manager;
    private final MessageService messages;

    public GameListener(GameManager manager,MessageService messages) {
        this.manager = manager;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        manager.playerJoined(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        manager.playerQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        manager.playerDied(player);
        Player killer = player.getKiller();
        event.setKeepInventory(true);
        event.setDroppedExp(0);
        event.setDeathMessage(messages.getWithPrefix("death.message",player.getName(),
                killer == null ? "环境" : killer.getName()));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent event) {
        manager.playerRespawn(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST,ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player victim = (Player)event.getEntity();
        Player attacker = null;
        if (event instanceof EntityDamageByEntityEvent) {
            attacker = resolvePlayer(((EntityDamageByEntityEvent)event).getDamager());
        }
        if (manager.shouldCancelDamage(victim,attacker)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST,ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player && manager.shouldCancelFood((Player)event.getEntity())) {
            event.setCancelled(true);
        }
    }

    private Player resolvePlayer(Entity entity) {
        if (entity instanceof Player) {
            return (Player)entity;
        }
        if (entity instanceof Projectile) {
            ProjectileSource shooter = ((Projectile)entity).getShooter();
            if (shooter instanceof Player) {
                return (Player)shooter;
            }
        }
        return null;
    }
}