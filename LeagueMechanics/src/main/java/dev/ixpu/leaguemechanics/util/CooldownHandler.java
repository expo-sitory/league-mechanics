package dev.ixpu.leaguemechanics.util;

import dev.ixpu.leaguemechanics.manager.SpellCastingManager;
import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.player.PlayerRuneData;
import dev.ixpu.leaguemechanics.entity.player.abilities.AbilityCastType;
import dev.ixpu.leaguemechanics.entity.player.abilities.ClassAbilities;
import dev.ixpu.leaguemechanics.debuff.DebuffType;
import dev.ixpu.leaguemechanics.manager.ClassAbilitiesManager;
import dev.ixpu.leaguemechanics.manager.ItemPassivesManager;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.RuneSlot;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CooldownHandler {
    protected final String id;
    protected final RunePath path;
    protected final RuneSlot slot;
    protected final RuneGroup group;
    protected boolean hasStacking;
    protected int maxStacks;
    protected double cooldownSeconds = 0.0;

    protected final Map<UUID, Long> playerCooldowns = new HashMap<>();

    /** Keystones: the rune is equipped in {@code slot} (RuneSlot.KEYSTONE). */
    public CooldownHandler(String id, RunePath path, RuneSlot slot) {
        this.id = id;
        this.path = path;
        this.slot = slot;
        this.group = null;
        this.hasStacking = false;
        this.maxStacks = 0;
    }

    /** Lesser runes: the rune belongs to a row, it has no fixed slot. */
    public CooldownHandler(String id, RunePath path, RuneGroup group) {
        this.id = id;
        this.path = path;
        this.slot = null;
        this.group = group;
        this.hasStacking = false;
        this.maxStacks = 0;
    }

    public CooldownHandler(String id) {
        this(id, null, (RuneSlot) null);
    }

    public String getId() {
        return id;
    }

    public RunePath getPath() {
        return path;
    }

    /** The slot of a keystone, null for lesser runes (see {@link #getGroup()}). */
    public RuneSlot getSlot() {
        return slot;
    }

    /** The row of a lesser rune, null for keystones. */
    public RuneGroup getGroup() {
        return group;
    }

    public boolean isLesserRune() {
        return group != null;
    }

    public void setCooldownSeconds(double seconds) {
        this.cooldownSeconds = seconds;
    }

    protected double effectiveCooldownSeconds(Player player) {
        return cooldownSeconds;
    }

    public boolean isOnCooldown(Player player) {
        double cooldownSeconds = effectiveCooldownSeconds(player);
        if (cooldownSeconds <= 0) {
            return false;
        }

        UUID uuid = player.getUniqueId();
        Long lastActivation = playerCooldowns.get(uuid);

        if (lastActivation == null) {
            return false;
        }

        long currentTime = System.currentTimeMillis();
        long cooldownMs = (long) (cooldownSeconds * 1000);
        return (currentTime - lastActivation) < cooldownMs;
    }

    public double getRemainingCooldown(Player player) {
        double cooldownSeconds = effectiveCooldownSeconds(player);
        if (cooldownSeconds <= 0) {
            return 0;
        }

        UUID uuid = player.getUniqueId();
        Long lastActivation = playerCooldowns.get(uuid);

        if (lastActivation == null) {
            return 0;
        }

        long currentTime = System.currentTimeMillis();
        long cooldownMs = (long) (cooldownSeconds * 1000);
        long elapsed = currentTime - lastActivation;
        long remaining = cooldownMs - elapsed;

        return Math.max(0, remaining / 1000.0);
    }

    public Long getLastActivation(Player player) {
        return playerCooldowns.get(player.getUniqueId());
    }

    public void resetCooldown(Player player) {
        resetCooldown(player, System.currentTimeMillis());
    }

    public void resetCooldown(Player player, long startMillis) {
        playerCooldowns.put(player.getUniqueId(), startMillis);
    }

    public void clearPlayerCooldown(Player player) {
        clearPlayerCooldown(player.getUniqueId());
    }

    public void clearPlayerCooldown(UUID uuid) {
        playerCooldowns.remove(uuid);
    }

    public boolean reduceRemainingCooldown(Player player, double fraction) {
        Long lastActivation = playerCooldowns.get(player.getUniqueId());
        if (lastActivation == null || fraction <= 0) {
            return false;
        }
        double remaining = getRemainingCooldown(player);
        if (remaining <= 0) {
            return false;
        }
        long reductionMs = (long) (remaining * Math.min(1.0, fraction) * 1000.0);
        playerCooldowns.put(player.getUniqueId(), lastActivation - reductionMs);
        return reductionMs > 0;
    }

    public String getCooldownDisplay(Player player) {
        double remaining = getRemainingCooldown(player);
        if (remaining <= 0) {
            return "";
        }
        return String.format("§7%.1fs", remaining);
    }

    public boolean reduceAllCooldowns(Player player, double fraction) {
        boolean reduced = ClassAbilitiesManager.getInstance().reduceCooldowns(player, fraction);
        reduced |= ItemPassivesManager.getInstance().reduceCooldowns(player, fraction);
        reduced |= SpellCastingManager.getInstance().reduceCooldowns(player, fraction);

        PlayerRuneData runeData = LeagueMechanics.getInstance().getRuneManager().getPlayerRuneData(player);
        if (runeData != null) {
            for (CooldownHandler rune : runeData.getAllRunes()) {
                if (rune == null || rune == this) continue;
                if (rune.reduceRemainingCooldown(player, fraction)) reduced = true;
            }
        }
        return reduced;
    }

    public double getBonusAttackSpeed(Player player) {
        return 0.0;
    }

    public double getBonusAbilityHaste(Player player) {
        return 0.0;
    }

    public double getBonusMovementSpeed(Player player) {
        return 0.0;
    }

    public double getBonusAdaptiveDamagePercent(Player player) {
        return 0.0;
    }

    public double getBonusArmor(Player player) {
        return 0.0;
    }

    public double getBonusMagicResist(Player player) {
        return 0.0;
    }

    public double modifyIncomingPlayerDamage(Player victim, Player attacker, double damage) {
        return damage;
    }

    public double modifyOutgoingDamage(Player attacker, org.bukkit.entity.LivingEntity target, double damage) {
        return damage;
    }

    public double getBonusHealthRegen(Player player) {
        return 0.0;
    }

    public double getBonusHealingMultiplier(Player player) {
        return 0.0;
    }

    public double getBonusHealingReceivedPercent(Player player) {
        return 0.0;
    }

    public double getBonusLifeSteal(Player player) {
        return 0.0;
    }

    public void onEnable(Player player) {}

    public void onDisable(Player player) {}

    public void tick(Player player) {}

    public String getDisplaySection(Player player) {
        return "";
    }

    public void onPlayerDamage(Player player, double damage) {}

    public void onAttack(Player attacker, Entity target) {}

    public void onProjectileHit(Player shooter, Entity hitEntity) {}

    public void onTakedown(Player attacker, Player victim, boolean isKill) {}

    public void onMobKill(Player killer, org.bukkit.entity.LivingEntity victim) {}

    public void onAbilityCastStart(Player caster, ClassAbilities skill, AbilityCastType context) {}

    public void onAbilityCast(Player caster, ClassAbilities skill, AbilityCastType context) {}

    public void onCrowdControl(Player source, Player target, DebuffType type) {}

    public void onPotionEffectGain(Player player, org.bukkit.potion.PotionEffect effect) {}

    public void onCrit(Player player) {}

    public void onBlockBreak(Player player, int blocksBroken) {}

    public void onShieldBlock(Player player) {}

    public void onDashOrDoubleJump(Player player) {}
}