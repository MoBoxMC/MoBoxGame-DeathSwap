package org.moboxmc.MoBoxGame.DeathSwap.Player;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 玩家进入游戏前的状态快照，用于结算后恢复大厅物品和基础状态。
 */
public final class PlayerSnapshot {
    private final Location location;
    private final ItemStack[] contents;
    private final ItemStack[] armorContents;
    private final ItemStack[] extraContents;
    private final int heldItemSlot;
    private final double health;
    private final double absorption;
    private final int foodLevel;
    private final float saturation;
    private final float exhaustion;
    private final int level;
    private final float exp;
    private final int totalExperience;
    private final GameMode gameMode;
    private final boolean allowFlight;
    private final boolean flying;
    private final float walkSpeed;
    private final float flySpeed;
    private final int fireTicks;
    private final float fallDistance;
    private final int noDamageTicks;
    private final List<PotionEffect> potionEffects;

    private PlayerSnapshot(Player player) {
        this.location = player.getLocation().clone();
        PlayerInventory inventory = player.getInventory();
        this.contents = cloneItems(inventory.getContents());
        this.armorContents = cloneItems(inventory.getArmorContents());
        this.extraContents = cloneItems(inventory.getExtraContents());
        this.heldItemSlot = inventory.getHeldItemSlot();
        this.health = player.getHealth();
        this.absorption = player.getAbsorptionAmount();
        this.foodLevel = player.getFoodLevel();
        this.saturation = player.getSaturation();
        this.exhaustion = player.getExhaustion();
        this.level = player.getLevel();
        this.exp = player.getExp();
        this.totalExperience = player.getTotalExperience();
        this.gameMode = player.getGameMode();
        this.allowFlight = player.getAllowFlight();
        this.flying = player.isFlying();
        this.walkSpeed = player.getWalkSpeed();
        this.flySpeed = player.getFlySpeed();
        this.fireTicks = player.getFireTicks();
        this.fallDistance = player.getFallDistance();
        this.noDamageTicks = player.getNoDamageTicks();
        Collection<PotionEffect> active = player.getActivePotionEffects();
        this.potionEffects = new ArrayList<PotionEffect>(active);
    }

    public static PlayerSnapshot capture(Player player) {
        return new PlayerSnapshot(player);
    }

    public Location getLocation() {
        return location.clone();
    }

    public void restore(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        player.setGameMode(gameMode == null ? GameMode.SURVIVAL : gameMode);
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setContents(cloneItems(contents));
        inventory.setArmorContents(cloneItems(armorContents));
        inventory.setExtraContents(cloneItems(extraContents));
        inventory.setHeldItemSlot(Math.max(0,Math.min(8,heldItemSlot)));

        Collection<PotionEffect> current = new ArrayList<PotionEffect>(player.getActivePotionEffects());
        for (PotionEffect effect : current) {
            player.removePotionEffect(effect.getType());
        }
        for (PotionEffect effect : potionEffects) {
            player.addPotionEffect(effect,true);
        }

        player.setAbsorptionAmount(absorption);
        double maxHealth = Math.max(1.0D,player.getMaxHealth());
        player.setHealth(Math.max(1.0D,Math.min(health,maxHealth)));
        player.setFoodLevel(foodLevel);
        player.setSaturation(saturation);
        player.setExhaustion(exhaustion);
        player.setLevel(level);
        player.setExp(exp);
        player.setTotalExperience(totalExperience);
        player.setAllowFlight(allowFlight);
        player.setFlying(flying && allowFlight);
        player.setWalkSpeed(walkSpeed);
        player.setFlySpeed(flySpeed);
        player.setFireTicks(fireTicks);
        player.setFallDistance(fallDistance);
        player.setNoDamageTicks(noDamageTicks);
        player.setInvulnerable(false);
    }

    private static ItemStack[] cloneItems(ItemStack[] source) {
        if (source == null) {
            return new ItemStack[0];
        }
        ItemStack[] copy = new ItemStack[source.length];
        for (int i = 0; i < source.length; i++) {
            copy[i] = source[i] == null ? null : source[i].clone();
        }
        return copy;
    }
}