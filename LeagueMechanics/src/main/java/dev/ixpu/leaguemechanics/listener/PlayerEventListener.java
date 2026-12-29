package dev.ixpu.leaguemechanics.listener;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.item.passives.ItemPassivesRegistry;
import dev.ixpu.leaguemechanics.item.passives.basic.dark_seal;
import dev.ixpu.leaguemechanics.manager.CombatStateManager;
import dev.ixpu.leaguemechanics.manager.ItemStatsManager;
import dev.ixpu.leaguemechanics.manager.RuneManager;
import dev.ixpu.leaguemechanics.manager.CritManager;

import dev.ixpu.leaguemechanics.entity.player.PlayerRuneData;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;

import dev.ixpu.leaguemechanics.util.CooldownHandler;
import dev.ixpu.leaguemechanics.util.CooldownGate;
import dev.ixpu.leaguemechanics.util.RuneRegistry;
import dev.ixpu.leaguemechanics.rune.shards.RuneShard;

import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.attribute.Attribute;

import dev.ixpu.leaguemechanics.util.RunePersistence;
import java.util.UUID;


public class PlayerEventListener implements Listener, CooldownGate {

    private final RuneManager runeManager;
    private final RuneRegistry runeRegistry;
    private final ItemStatsManager itemStatsManager;
    private final PlayerStatsListener playerStatsListener;
    private final PlayerInventoryListener playerInventoryListener;
    private final DamageListener damageListener;
    private final CombatStateManager combatState = CombatStateManager.getInstance();
    private final RunePersistence runePersistence;
    private final LeagueMechanics plugin;

    public PlayerEventListener(LeagueMechanics plugin, PlayerStatsListener playerStatsListener, DamageListener damageListener) {
        this.runeManager = plugin.getRuneManager();
        this.runeRegistry = plugin.getRuneRegistry();
        this.itemStatsManager = plugin.getStatsManager();
        this.runePersistence = new RunePersistence(plugin);
        this.damageListener = damageListener;
        this.playerStatsListener = playerStatsListener;
        this.playerInventoryListener = new PlayerInventoryListener(plugin, playerStatsListener);
        this.plugin = plugin;
    }

    public void applyMovementSpeed(Player player) {
        playerStatsListener.applyMovementSpeedModifier(player);
    }

    public void applyPlayerStats(Player player) {
        playerStatsListener.applyPlayerStats(player);
    }

    public void removeAllAttributeModifiers(Player player) {
        playerStatsListener.removeAllAttributeModifiers(player);
    }

    public void cancelPendingTasks(UUID playerId) {
        playerInventoryListener.cancelPendingTasks(playerId);
    }

    @Override
    public boolean letRunesThrough(Player player) {
        return damageListener.letRunesThrough(player);
    }

    @Override
    public boolean isAnyHotbarOnCooldown(Player player) {
        return damageListener.isAnyHotbarOnCooldown(player);
    }

    public void removeFromHotbar(Player player, int slot) {
        playerInventoryListener.removeFromHotbar(player, slot);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        runeManager.loadPlayerRunes(player);
        org.bukkit.Bukkit.getScheduler().runTaskLater(dev.ixpu.leaguemechanics.LeagueMechanics.getInstance(),
                () -> dev.ixpu.leaguemechanics.manager.ItemPassivesManager.getInstance().syncItemCooldowns(player), 10L);
        dev.ixpu.leaguemechanics.entity.player.PlayerClass.loadPlayerClass(player);
        UUID uuid = player.getUniqueId();
        String[] shardNames = runePersistence.loadRuneShards(uuid);
        if (shardNames != null && shardNames.length >= 3) {
            try {
                if (shardNames[0] != null && shardNames[1] != null && shardNames[2] != null) {
                    RuneShard row1 = RuneShard.valueOf(shardNames[0]);
                    RuneShard row2 = RuneShard.valueOf(shardNames[1]);
                    RuneShard row3 = RuneShard.valueOf(shardNames[2]);
                    PlayerStats.getOrCreate(player).getRuneShards(player).selectShards(row1, row2, row3);
                }
            } catch (IllegalArgumentException e) {
                //
            }
        }
        applyPlayerStats(player);
        dev.ixpu.leaguemechanics.entity.player.PlayerKDA.getInstance().loadForPlayer(uuid);

        float healthPercentage = plugin.getMySQLManager().loadPlayerHealthPercentage(uuid);
        double maxHealth = player.getAttribute(Attribute.MAX_HEALTH).getValue();
        double targetHealth = maxHealth * (healthPercentage / 100.0);

        if (targetHealth > maxHealth) {
            targetHealth = maxHealth;
        }
        player.setHealth(targetHealth);

        CooldownHandler glacial = runeRegistry.getRune("glacial-augment");
        if (glacial instanceof dev.ixpu.leaguemechanics.rune.paths.inspiration.GlacialAugment glacialAugment) {
            glacialAugment.reapplyDebuffsForRejoin(player);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        double maxHealth = player.getAttribute(Attribute.MAX_HEALTH).getValue();
        double currentHealth = player.getHealth();
        float healthPercentage = (float) ((currentHealth / maxHealth) * 100.0);
        plugin.getMySQLManager().savePlayerHealthPercentage(uuid, healthPercentage);

        runeManager.unloadPlayerRunes(player);
        dev.ixpu.leaguemechanics.entity.player.PlayerClass.unloadPlayer(uuid);
        combatState.clearPlayer(uuid);
        dev.ixpu.leaguemechanics.entity.player.PlayerKDA.getInstance().saveForPlayer(uuid);

        if (ItemPassivesRegistry.getInstance().getPassive("dark-seal") instanceof dark_seal darkSeal) {
            darkSeal.clearStacks(player);
        }

        PlayerStats.invalidateCache(uuid);
        itemStatsManager.invalidateCache(uuid);
        CritManager.getInstance().removePlayer(player);
        removeAllAttributeModifiers(player);
        cancelPendingTasks(uuid);
        DamageListener.parryCooldown.cleanup(player);
        PlayerSkillListener.dashCooldown.cleanup(player);
        PlayerSkillListener.doubleJumpCooldown.cleanup(player);
    }

    @EventHandler
    public void onHealthRegen(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (event.getRegainReason() == EntityRegainHealthEvent.RegainReason.EATING ||
                event.getRegainReason() == EntityRegainHealthEvent.RegainReason.SATIATED) {
            event.setCancelled(true);
            return;
        }
        if (event.getRegainReason() != EntityRegainHealthEvent.RegainReason.CUSTOM) {
            event.setAmount(event.getAmount() * PlayerStats.getOrCreate(player).getEffectiveHealingMultiplier(player));
        }
    }

    @EventHandler
    public void onPotionEffect(EntityPotionEffectEvent event) {
        if (event.getAction() != EntityPotionEffectEvent.Action.ADDED) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        PlayerRuneData runeData = runeManager.getPlayerRuneData(player);
        if (runeData == null) {
            return;
        }

        for (CooldownHandler rune : runeData.getAllRunes()) {
            if (rune == null) {
                continue;
            }
            rune.onPotionEffectGain(player, event.getNewEffect());
        }
    }

    public void applyHealthModifier(Player player) {
        playerStatsListener.applyHealthModifier(player);
    }
}